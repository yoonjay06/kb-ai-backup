package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.ManagedTradeHistory;
import com.kb.tradeon.domain.TradeAlert;
import com.kb.tradeon.domain.TradeDocumentChecklistItem;
import com.kb.tradeon.dto.ManagedTradeHistoryResponse;
import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.TradeAlertResponse;
import com.kb.tradeon.dto.TradeDocumentChecklistItemResponse;
import com.kb.tradeon.dto.TradeDocumentChecklistUpdateRequest;
import com.kb.tradeon.repository.ManagedTradeHistoryRepository;
import com.kb.tradeon.repository.ManagedTradeRepository;
import com.kb.tradeon.repository.TradeAlertRepository;
import com.kb.tradeon.repository.TradeDocumentChecklistRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ManagedTradeService {

    private static final Logger log = LoggerFactory.getLogger(ManagedTradeService.class);

    private final ManagedTradeRepository managedTradeRepository;
    private final ManagedTradeHistoryRepository managedTradeHistoryRepository;
    private final TradeAlertRepository tradeAlertRepository;
    private final TradeDocumentChecklistRepository tradeDocumentChecklistRepository;
    private final EcosClient ecosClient;
    private final AuthService authService;

    public ManagedTradeService(
            ManagedTradeRepository managedTradeRepository,
            ManagedTradeHistoryRepository managedTradeHistoryRepository,
            TradeAlertRepository tradeAlertRepository,
            TradeDocumentChecklistRepository tradeDocumentChecklistRepository,
            EcosClient ecosClient,
            AuthService authService
    ) {
        this.managedTradeRepository = managedTradeRepository;
        this.managedTradeHistoryRepository = managedTradeHistoryRepository;
        this.tradeAlertRepository = tradeAlertRepository;
        this.tradeDocumentChecklistRepository = tradeDocumentChecklistRepository;
        this.ecosClient = ecosClient;
        this.authService = authService;
    }

    public ManagedTradeResponse create(String authorizationHeader, ManagedTradeRequest request) {
        AppUser user = authService.requireUser(authorizationHeader);
        log.info("managed trade create requested. user={}, tradeType={}, currency={}, amount={}",
                user.getUsername(), request.tradeType(), request.currency(), request.tradeAmount());

        ManagedTrade trade = managedTradeRepository.save(new ManagedTrade(
                user,
                request.tradeType(),
                request.country(),
                request.currency(),
                request.tradeAmount(),
                request.settlementDate(),
                request.targetRate(),
                request.warningRate(),
                request.lossLimitKrw()
        ));

        log.info("managed trade created. tradeId={}, user={}", trade.getId(), user.getUsername());
        return toResponse(trade);
    }

    public List<ManagedTradeResponse> findRecent(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        return managedTradeRepository.findTop20ByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ManagedTradeStatusResponse getStatus(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);

        RateSnapshot rates = latestRateSnapshot(trade.getCurrency());
        ManagedTradeStatusResponse status = buildStatus(trade, rates.currentRate(), rates.previousRate());
        persistMonitoringResult(trade, status);
        return status;
    }

    public List<ManagedTradeStatusResponse> findRecentStatuses(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        Map<String, RateSnapshot> rateSnapshots = new ConcurrentHashMap<>();
        return managedTradeRepository.findTop20ByUserOrderByCreatedAtDesc(user)
                .stream()
                .sorted(Comparator.comparing(ManagedTrade::getSettlementDate))
                .map(trade -> {
                    RateSnapshot rates = rateSnapshots.computeIfAbsent(trade.getCurrency(), this::latestRateSnapshot);
                    ManagedTradeStatusResponse status = buildStatus(trade, rates.currentRate(), rates.previousRate());
                    persistMonitoringResult(trade, status);
                    return status;
                })
                .toList();
    }

    public List<ManagedTradeHistoryResponse> findHistory(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);

        return managedTradeHistoryRepository.findTop30ByTradeOrderBySnapshotDateDesc(trade)
                .stream()
                .sorted(Comparator.comparing(ManagedTradeHistory::getSnapshotDate))
                .map(ManagedTradeHistoryResponse::from)
                .toList();
    }

    public List<TradeAlertResponse> findAlerts(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        return tradeAlertRepository.findTop30ByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(TradeAlertResponse::from)
                .toList();
    }

    public TradeAlertResponse markAlertRead(String authorizationHeader, Long alertId) {
        AppUser user = authService.requireUser(authorizationHeader);
        TradeAlert alert = tradeAlertRepository.findByIdAndUser(alertId, user)
                .orElseThrow(() -> new EntityNotFoundException("알림을 찾을 수 없습니다. id=" + alertId));
        alert.markRead();
        return TradeAlertResponse.from(tradeAlertRepository.save(alert));
    }

    public TradeAlertResponse markAlertUnread(String authorizationHeader, Long alertId) {
        AppUser user = authService.requireUser(authorizationHeader);
        TradeAlert alert = tradeAlertRepository.findByIdAndUser(alertId, user)
                .orElseThrow(() -> new EntityNotFoundException("알림을 찾을 수 없습니다. id=" + alertId));
        alert.markUnread();
        return TradeAlertResponse.from(tradeAlertRepository.save(alert));
    }

    public void deleteAlert(String authorizationHeader, Long alertId) {
        AppUser user = authService.requireUser(authorizationHeader);
        TradeAlert alert = tradeAlertRepository.findByIdAndUser(alertId, user)
                .orElseThrow(() -> new EntityNotFoundException("알림을 찾을 수 없습니다. id=" + alertId));
        tradeAlertRepository.delete(alert);
    }

    public List<TradeDocumentChecklistItemResponse> findDocumentChecklist(
            String authorizationHeader,
            Long tradeId,
            String productKey
    ) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(tradeId, user);
        return tradeDocumentChecklistRepository.findByUserAndTradeAndProductKeyOrderByDocumentName(user, trade, productKey)
                .stream()
                .map(TradeDocumentChecklistItemResponse::from)
                .toList();
    }

    public TradeDocumentChecklistItemResponse updateDocumentChecklist(
            String authorizationHeader,
            Long tradeId,
            TradeDocumentChecklistUpdateRequest request
    ) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(tradeId, user);
        TradeDocumentChecklistItem item = tradeDocumentChecklistRepository
                .findByUserAndTradeAndProductKeyAndDocumentName(user, trade, request.productKey(), request.documentName())
                .map(existing -> {
                    existing.update(request.checked(), request.productName());
                    return existing;
                })
                .orElseGet(() -> new TradeDocumentChecklistItem(
                        user,
                        trade,
                        request.productKey(),
                        request.productName(),
                        request.documentName(),
                        request.checked()
                ));

        return TradeDocumentChecklistItemResponse.from(tradeDocumentChecklistRepository.save(item));
    }

    public int refreshAllTradeStatuses() {
        Map<String, RateSnapshot> rateSnapshots = new ConcurrentHashMap<>();
        List<ManagedTrade> trades = managedTradeRepository.findAllByOrderByCreatedAtDesc();
        trades.forEach(trade -> {
            RateSnapshot rates = rateSnapshots.computeIfAbsent(trade.getCurrency(), this::latestRateSnapshot);
            ManagedTradeStatusResponse status = buildStatus(trade, rates.currentRate(), rates.previousRate());
            persistMonitoringResult(trade, status);
        });
        return trades.size();
    }

    public void delete(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        log.info("managed trade deleted. tradeId={}, user={}", id, user.getUsername());
        tradeDocumentChecklistRepository.deleteByTrade(trade);
        tradeAlertRepository.deleteByTrade(trade);
        managedTradeHistoryRepository.deleteByTrade(trade);
        managedTradeRepository.delete(trade);
    }

    private ManagedTrade findTradeForUser(Long id, AppUser user) {
        return managedTradeRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new EntityNotFoundException("관리 거래를 찾을 수 없습니다. id=" + id));
    }

    private void persistMonitoringResult(ManagedTrade trade, ManagedTradeStatusResponse status) {
        saveDailyHistory(trade, status);
        createAlertsIfNeeded(trade, status);
    }

    private void saveDailyHistory(ManagedTrade trade, ManagedTradeStatusResponse status) {
        LocalDate today = LocalDate.now();
        if (managedTradeHistoryRepository.findByTradeAndSnapshotDate(trade, today).isPresent()) {
            return;
        }

        managedTradeHistoryRepository.save(new ManagedTradeHistory(
                trade,
                today,
                status.currentRate(),
                Math.round(status.expectedKrwAmount()),
                status.changeFromPreviousKrw(),
                status.estimatedLossKrw(),
                status.status()
        ));
    }

    private void createAlertsIfNeeded(ManagedTrade trade, ManagedTradeStatusResponse status) {
        if ("stable".equals(status.status())) {
            return;
        }

        String alertType = "risk".equals(status.status()) ? "LOSS_LIMIT" : "WARNING_RATE";
        if (alertAlreadyCreatedToday(trade, alertType)) {
            return;
        }

        TradeAlert alert = tradeAlertRepository.save(new TradeAlert(
                trade.getUser(),
                trade,
                alertType,
                status.message()
        ));
        log.info("trade alert created. alertId={}, tradeId={}, alertType={}", alert.getId(), trade.getId(), alertType);
    }

    private boolean alertAlreadyCreatedToday(ManagedTrade trade, String alertType) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        return tradeAlertRepository.existsByTradeAndAlertTypeAndCreatedAtBetween(trade, alertType, start, end);
    }

    private ManagedTradeStatusResponse buildStatus(ManagedTrade trade, double currentRate, double previousRate) {
        long expectedKrwAmount = Math.round(trade.getTradeAmount() * currentRate);
        long previousExpectedKrwAmount = Math.round(trade.getTradeAmount() * previousRate);
        long changeFromPrevious = expectedKrwAmount - previousExpectedKrwAmount;
        long estimatedLoss = estimateLoss(trade, currentRate);
        Double targetGapPct = targetGapPct(trade, currentRate);
        String status = determineStatus(trade, currentRate, estimatedLoss);
        List<String> actions = buildActions(trade, status, estimatedLoss);

        return new ManagedTradeStatusResponse(
                trade.getId(),
                trade.getTradeType(),
                trade.getCountry(),
                trade.getCurrency(),
                trade.getTradeAmount(),
                trade.getSettlementDate(),
                round(currentRate),
                round(previousRate),
                expectedKrwAmount,
                previousExpectedKrwAmount,
                changeFromPrevious,
                targetGapPct,
                status,
                statusLabel(status),
                statusMessage(trade, status, estimatedLoss, targetGapPct),
                estimatedLoss,
                actions
        );
    }

    private RateSnapshot latestRateSnapshot(String currency) {
        List<Double> rates = ecosClient.fetchRecentDailyRates(currency, 14);
        double currentRate = rates.get(rates.size() - 1);
        double previousRate = rates.size() >= 2 ? rates.get(rates.size() - 2) : currentRate;
        return new RateSnapshot(currentRate, previousRate);
    }

    private long estimateLoss(ManagedTrade trade, double currentRate) {
        Double baseRate = trade.getTargetRate();
        if (baseRate == null) {
            return 0L;
        }

        double diff = "export".equals(trade.getTradeType())
                ? baseRate - currentRate
                : currentRate - baseRate;
        return Math.max(0L, Math.round(diff * trade.getTradeAmount()));
    }

    private Double targetGapPct(ManagedTrade trade, double currentRate) {
        if (trade.getTargetRate() == null || trade.getTargetRate() == 0) {
            return null;
        }
        double gap = (currentRate - trade.getTargetRate()) / trade.getTargetRate() * 100.0;
        return round(gap);
    }

    private String determineStatus(ManagedTrade trade, double currentRate, long estimatedLoss) {
        if (trade.getLossLimitKrw() != null && estimatedLoss >= trade.getLossLimitKrw()) {
            return "risk";
        }

        if (trade.getWarningRate() != null) {
            boolean warning = "export".equals(trade.getTradeType())
                    ? currentRate <= trade.getWarningRate()
                    : currentRate >= trade.getWarningRate();
            if (warning) {
                return "caution";
            }
        }

        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), trade.getSettlementDate());
        if (daysLeft <= 14) {
            return "caution";
        }

        return "stable";
    }

    private String statusLabel(String status) {
        return switch (status) {
            case "risk" -> "위험";
            case "caution" -> "주의";
            default -> "안정";
        };
    }

    private String statusMessage(ManagedTrade trade, String status, long estimatedLoss, Double targetGapPct) {
        String gapText = targetGapPct == null ? "" : " 목표환율 대비 " + targetGapPct + "%입니다.";
        if ("risk".equals(status)) {
            return "예상 손실이 설정한 손실한도에 도달했거나 초과했습니다." + gapText;
        }
        if ("caution".equals(status)) {
            return "결제일이 가까워졌거나 주의 환율 구간에 진입했습니다." + gapText;
        }
        return "현재는 설정한 기준 안에서 관리되고 있습니다." + gapText;
    }

    private List<String> buildActions(ManagedTrade trade, String status, long estimatedLoss) {
        List<String> actions = new ArrayList<>();
        if ("risk".equals(status)) {
            actions.add("선물환 견적을 우선 확인하세요.");
            actions.add("환변동보험 가입 가능 여부를 즉시 확인하세요.");
            actions.add("설정 손실한도 초과 여부를 내부 담당자에게 공유하세요.");
        } else if ("caution".equals(status)) {
            actions.add("입금/지급 예정일 기준 선물환 만기일을 확인하세요.");
            actions.add("계약서와 인보이스 등 상품 상담 서류를 준비하세요.");
            actions.add("목표환율과 주의환율을 현재 시장 기준으로 재점검하세요.");
        } else {
            actions.add("현재 환율과 목표환율 차이를 확인하세요.");
            actions.add("거래를 등록해 매일 예상 손익 변화를 추적하세요.");
        }

        if ("export".equals(trade.getTradeType())) {
            actions.add("수출계약서 또는 수출신용장 보유 여부를 확인하세요.");
        } else {
            actions.add("수입계약서와 결제 조건 확정 여부를 확인하세요.");
        }

        if (estimatedLoss > 0) {
            actions.add("현재 기준 예상 손실 " + String.format("%,d", estimatedLoss) + "원을 확인하세요.");
        }

        return actions;
    }

    private ManagedTradeResponse toResponse(ManagedTrade trade) {
        return new ManagedTradeResponse(
                trade.getId(),
                trade.getTradeType(),
                trade.getCountry(),
                trade.getCurrency(),
                trade.getTradeAmount(),
                trade.getSettlementDate(),
                trade.getTargetRate(),
                trade.getWarningRate(),
                trade.getLossLimitKrw(),
                trade.getCreatedAt()
        );
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record RateSnapshot(double currentRate, double previousRate) {
    }
}
