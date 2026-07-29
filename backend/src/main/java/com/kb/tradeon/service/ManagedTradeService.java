package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.ManagedTradeHistory;
import com.kb.tradeon.domain.TradeAlert;
import com.kb.tradeon.domain.TradeTodayActionItem;
import com.kb.tradeon.dto.ManagedTradeHistorySummaryResponse;
import com.kb.tradeon.dto.ManagedTradeHistoryResponse;
import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.PortfolioCurrencyExposureResponse;
import com.kb.tradeon.dto.PortfolioRiskResponse;
import com.kb.tradeon.dto.TradeAlertResponse;
import com.kb.tradeon.dto.TradeTodayActionResponse;
import com.kb.tradeon.dto.TradeTodayActionUpdateRequest;
import com.kb.tradeon.repository.ManagedTradeHistoryRepository;
import com.kb.tradeon.repository.ManagedTradeRepository;
import com.kb.tradeon.repository.TradeAlertRepository;
import com.kb.tradeon.repository.TradeDocumentChecklistRepository;
import com.kb.tradeon.repository.TradeTodayActionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final TradeTodayActionRepository tradeTodayActionRepository;
    private final EcosClient ecosClient;
    private final AuthService authService;
    private final RiskDecisionService riskDecisionService;

    public ManagedTradeService(
            ManagedTradeRepository managedTradeRepository,
            ManagedTradeHistoryRepository managedTradeHistoryRepository,
            TradeAlertRepository tradeAlertRepository,
            TradeDocumentChecklistRepository tradeDocumentChecklistRepository,
            TradeTodayActionRepository tradeTodayActionRepository,
            EcosClient ecosClient,
            AuthService authService,
            RiskDecisionService riskDecisionService
    ) {
        this.managedTradeRepository = managedTradeRepository;
        this.managedTradeHistoryRepository = managedTradeHistoryRepository;
        this.tradeAlertRepository = tradeAlertRepository;
        this.tradeDocumentChecklistRepository = tradeDocumentChecklistRepository;
        this.tradeTodayActionRepository = tradeTodayActionRepository;
        this.ecosClient = ecosClient;
        this.authService = authService;
        this.riskDecisionService = riskDecisionService;
    }

    public ManagedTradeResponse create(String authorizationHeader, ManagedTradeRequest request) {
        AppUser user = authService.requireUser(authorizationHeader);
        log.info("managed trade create requested. user={}, tradeType={}, currency={}, amount={}",
                user.getUsername(), request.tradeType(), request.currency(), request.tradeAmount());

        ManagedTrade tradeToSave = new ManagedTrade(
                user,
                request.tradeType(),
                request.country(),
                request.currency(),
                request.tradeAmount(),
                request.settlementDate(),
                request.targetRate(),
                request.warningRate(),
                request.lossLimitKrw()
        );
        tradeToSave.update(
                request.tradeType(),
                request.country(),
                request.currency(),
                request.tradeAmount(),
                request.settlementDate(),
                request.targetRate(),
                request.warningRate(),
                request.lossLimitKrw(),
                request.alertEnabled(),
                request.hasContract(),
                request.hasLetterOfCredit(),
                request.settlementDateConfirmed(),
                request.sme(),
                request.paymentMethodConfirmed(),
                request.repeatTrade(),
                request.buyerCreditStable(),
                request.collateralAvailable()
        );
        ManagedTrade trade = managedTradeRepository.save(tradeToSave);

        log.info("managed trade created. tradeId={}, user={}", trade.getId(), user.getUsername());
        return toResponse(trade);
    }

    public ManagedTradeResponse update(String authorizationHeader, Long id, ManagedTradeRequest request) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        trade.update(
                request.tradeType(),
                request.country(),
                request.currency(),
                request.tradeAmount(),
                request.settlementDate(),
                request.targetRate(),
                request.warningRate(),
                request.lossLimitKrw(),
                request.alertEnabled(),
                request.hasContract(),
                request.hasLetterOfCredit(),
                request.settlementDateConfirmed(),
                request.sme(),
                request.paymentMethodConfirmed(),
                request.repeatTrade(),
                request.buyerCreditStable(),
                request.collateralAvailable()
        );
        return toResponse(managedTradeRepository.save(trade));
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
        List<ManagedTrade> portfolio = managedTradeRepository.findByUserOrderByCreatedAtDesc(user);

        RateSnapshot rates = latestRateSnapshot(trade.getCurrency());
        ManagedTradeStatusResponse status = buildStatus(
                trade,
                rates.currentRate(),
                rates.previousRate(),
                portfolioExposureFactor(trade, portfolio)
        );
        persistMonitoringResult(trade, status);
        return status;
    }

    public List<ManagedTradeStatusResponse> findRecentStatuses(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        Map<String, RateSnapshot> rateSnapshots = new ConcurrentHashMap<>();
        List<ManagedTrade> portfolio = managedTradeRepository.findByUserOrderByCreatedAtDesc(user);
        return managedTradeRepository.findTop20ByUserOrderByCreatedAtDesc(user)
                .stream()
                .sorted(Comparator.comparing(ManagedTrade::getSettlementDate))
                .map(trade -> {
                    RateSnapshot rates = rateSnapshots.computeIfAbsent(trade.getCurrency(), this::latestRateSnapshot);
                    ManagedTradeStatusResponse status = buildStatus(
                            trade,
                            rates.currentRate(),
                            rates.previousRate(),
                            portfolioExposureFactor(trade, portfolio)
                    );
                    persistMonitoringResult(trade, status);
                    return status;
                })
                .toList();
    }

    public PortfolioRiskResponse getPortfolioRisk(String authorizationHeader) {
        AppUser user = authService.requireUser(authorizationHeader);
        List<ManagedTrade> trades = managedTradeRepository.findByUserOrderByCreatedAtDesc(user);
        Map<String, RateSnapshot> rateSnapshots = new ConcurrentHashMap<>();
        Map<String, CurrencyExposure> exposures = new ConcurrentHashMap<>();

        for (ManagedTrade trade : trades) {
            CurrencyExposure exposure = exposures.computeIfAbsent(trade.getCurrency(), CurrencyExposure::new);
            if ("export".equals(trade.getTradeType())) {
                exposure.addExport(trade.getTradeAmount());
            } else {
                exposure.addImport(trade.getTradeAmount());
            }
        }

        List<PortfolioCurrencyExposureResponse> currencyResponses = exposures.values()
                .stream()
                .sorted(Comparator.comparing(CurrencyExposure::currency))
                .map(exposure -> {
                    double currentRate = rateSnapshots.computeIfAbsent(exposure.currency(), this::latestRateSnapshot).currentRate();
                    long grossExposureKrw = Math.round((exposure.exportAmount() + exposure.importAmount()) * currentRate);
                    long netExposureKrw = Math.round(Math.abs(exposure.netAmount()) * currentRate);
                    long naturalHedgeReductionKrw = Math.max(0L, grossExposureKrw - netExposureKrw);
                    double naturalHedgeReductionPct = grossExposureKrw == 0
                            ? 0.0
                            : round(naturalHedgeReductionKrw * 100.0 / grossExposureKrw);
                    String netDirection = exposure.netAmount() > 0
                            ? "export"
                            : exposure.netAmount() < 0 ? "import" : "balanced";

                    return new PortfolioCurrencyExposureResponse(
                            exposure.currency(),
                            exposure.exportAmount(),
                            exposure.importAmount(),
                            exposure.netAmount(),
                            netDirection,
                            round(currentRate),
                            grossExposureKrw,
                            netExposureKrw,
                            naturalHedgeReductionKrw,
                            naturalHedgeReductionPct
                    );
                })
                .toList();

        long totalGrossExposureKrw = currencyResponses.stream()
                .mapToLong(PortfolioCurrencyExposureResponse::grossExposureKrw)
                .sum();
        long totalNetExposureKrw = currencyResponses.stream()
                .mapToLong(PortfolioCurrencyExposureResponse::netExposureKrw)
                .sum();
        long naturalHedgeReductionKrw = Math.max(0L, totalGrossExposureKrw - totalNetExposureKrw);
        double naturalHedgeReductionPct = totalGrossExposureKrw == 0
                ? 0.0
                : round(naturalHedgeReductionKrw * 100.0 / totalGrossExposureKrw);

        return new PortfolioRiskResponse(
                trades.size(),
                totalGrossExposureKrw,
                totalNetExposureKrw,
                naturalHedgeReductionKrw,
                naturalHedgeReductionPct,
                portfolioSummary(trades.size(), totalNetExposureKrw, naturalHedgeReductionPct),
                currencyResponses
        );
    }

    public List<ManagedTradeHistoryResponse> findHistory(String authorizationHeader, Long id) {
        return findHistory(authorizationHeader, id, 30);
    }

    public List<ManagedTradeHistoryResponse> findHistory(String authorizationHeader, Long id, int days) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        int boundedDays = Math.max(1, Math.min(days, 180));
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(boundedDays - 1L);

        return managedTradeHistoryRepository.findByTradeAndSnapshotDateBetweenOrderBySnapshotDate(trade, startDate, endDate)
                .stream()
                .map(ManagedTradeHistoryResponse::from)
                .toList();
    }

    public ManagedTradeHistorySummaryResponse getHistorySummary(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        LocalDate today = LocalDate.now();

        Long current = expectedAmountAtOrBefore(trade, today);
        Long previous = expectedAmountAtOrBefore(trade, today.minusDays(1));
        Long weekAgo = expectedAmountAtOrBefore(trade, today.minusDays(7));
        Long monthAgo = expectedAmountAtOrBefore(trade, today.minusDays(30));

        return new ManagedTradeHistorySummaryResponse(
                current,
                previous,
                weekAgo,
                monthAgo,
                diff(current, previous),
                diff(current, weekAgo),
                diff(current, monthAgo)
        );
    }

    public List<TradeTodayActionResponse> findTodayActions(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        ManagedTradeStatusResponse status = getStatus(authorizationHeader, id);
        syncTodayActions(trade, status.todayActions());
        return tradeTodayActionRepository.findByTradeAndActionDateOrderById(trade, LocalDate.now())
                .stream()
                .map(TradeTodayActionResponse::from)
                .toList();
    }

    public TradeTodayActionResponse updateTodayAction(
            String authorizationHeader,
            Long tradeId,
            Long actionId,
            TradeTodayActionUpdateRequest request
    ) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(tradeId, user);
        TradeTodayActionItem item = tradeTodayActionRepository.findByIdAndTrade(actionId, trade)
                .orElseThrow(() -> new EntityNotFoundException("today action not found. id=" + actionId));
        item.setChecked(request.checked());
        return TradeTodayActionResponse.from(tradeTodayActionRepository.save(item));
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

    public int refreshAllTradeStatuses() {
        Map<String, RateSnapshot> rateSnapshots = new ConcurrentHashMap<>();
        List<ManagedTrade> trades = managedTradeRepository.findAllByOrderByCreatedAtDesc();
        trades.forEach(trade -> {
            RateSnapshot rates = rateSnapshots.computeIfAbsent(trade.getCurrency(), this::latestRateSnapshot);
            ManagedTradeStatusResponse status = buildStatus(
                    trade,
                    rates.currentRate(),
                    rates.previousRate(),
                    portfolioExposureFactor(trade, trades)
            );
            persistMonitoringResult(trade, status);
        });
        return trades.size();
    }

    public int refreshAllTradeStatusesForAdmin(String authorizationHeader) {
        authService.requireAdmin(authorizationHeader);
        return refreshAllTradeStatuses();
    }

    @Transactional
    public void delete(String authorizationHeader, Long id) {
        AppUser user = authService.requireUser(authorizationHeader);
        ManagedTrade trade = findTradeForUser(id, user);
        log.info("managed trade deleted. tradeId={}, user={}", id, user.getUsername());
        tradeDocumentChecklistRepository.deleteByTrade(trade);
        tradeTodayActionRepository.deleteByTrade(trade);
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
        syncTodayActions(trade, status.todayActions());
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
        if (!trade.isAlertEnabled()) {
            return;
        }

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

    private ManagedTradeStatusResponse buildStatus(
            ManagedTrade trade,
            double currentRate,
            double previousRate,
            double exposureFactor
    ) {
        long expectedKrwAmount = Math.round(trade.getTradeAmount() * currentRate);
        long previousExpectedKrwAmount = Math.round(trade.getTradeAmount() * previousRate);
        long changeFromPrevious = expectedKrwAmount - previousExpectedKrwAmount;
        long estimatedLoss = adjustLossForPortfolio(estimateLoss(trade, currentRate), exposureFactor);
        Double targetGapPct = targetGapPct(trade, currentRate);
        RiskDecisionService.RiskDecision decision = riskDecisionService.decide(trade, currentRate, estimatedLoss);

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
                decision.status(),
                decision.statusLabel(),
                decision.message(),
                estimatedLoss,
                decision.actions()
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

    private double portfolioExposureFactor(ManagedTrade trade, List<ManagedTrade> portfolio) {
        long exportAmount = 0L;
        long importAmount = 0L;
        for (ManagedTrade portfolioTrade : portfolio) {
            if (!sameUser(trade, portfolioTrade)) {
                continue;
            }
            if (!trade.getCurrency().equals(portfolioTrade.getCurrency())) {
                continue;
            }
            if ("export".equals(portfolioTrade.getTradeType())) {
                exportAmount += portfolioTrade.getTradeAmount();
            } else {
                importAmount += portfolioTrade.getTradeAmount();
            }
        }

        if ("export".equals(trade.getTradeType())) {
            return exposureFactor(Math.max(0L, exportAmount - importAmount), exportAmount);
        }
        return exposureFactor(Math.max(0L, importAmount - exportAmount), importAmount);
    }

    private double exposureFactor(long netAmount, long directionalAmount) {
        if (directionalAmount <= 0) {
            return 1.0;
        }
        return Math.max(0.0, Math.min(1.0, netAmount / (double) directionalAmount));
    }

    private long adjustLossForPortfolio(long estimatedLoss, double exposureFactor) {
        return Math.round(estimatedLoss * exposureFactor);
    }

    private boolean sameUser(ManagedTrade baseTrade, ManagedTrade portfolioTrade) {
        if (baseTrade.getUser() == null || portfolioTrade.getUser() == null) {
            return true;
        }
        Long baseUserId = baseTrade.getUser().getId();
        Long portfolioUserId = portfolioTrade.getUser().getId();
        if (baseUserId != null && portfolioUserId != null) {
            return baseUserId.equals(portfolioUserId);
        }
        return baseTrade.getUser().getUsername().equals(portfolioTrade.getUser().getUsername());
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
                trade.isAlertEnabled(),
                trade.isHasContract(),
                trade.isHasLetterOfCredit(),
                trade.isSettlementDateConfirmed(),
                trade.isSme(),
                trade.isPaymentMethodConfirmed(),
                trade.isRepeatTrade(),
                trade.isBuyerCreditStable(),
                trade.isCollateralAvailable(),
                trade.getCreatedAt()
        );
    }

    private void syncTodayActions(ManagedTrade trade, List<String> actionTexts) {
        LocalDate today = LocalDate.now();
        for (String actionText : actionTexts) {
            tradeTodayActionRepository.findByTradeAndActionDateAndActionText(trade, today, actionText)
                    .orElseGet(() -> tradeTodayActionRepository.save(new TradeTodayActionItem(
                            trade.getUser(),
                            trade,
                            today,
                            actionText
                    )));
        }
    }

    private Long expectedAmountAtOrBefore(ManagedTrade trade, LocalDate date) {
        return managedTradeHistoryRepository.findFirstByTradeAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(trade, date)
                .map(ManagedTradeHistory::getExpectedKrwAmount)
                .orElse(null);
    }

    private Long diff(Long current, Long baseline) {
        if (current == null || baseline == null) {
            return null;
        }
        return current - baseline;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String portfolioSummary(int tradeCount, long totalNetExposureKrw, double naturalHedgeReductionPct) {
        if (tradeCount == 0) {
            return "등록된 거래가 없어 포트폴리오 순노출을 계산할 수 없습니다.";
        }
        if (naturalHedgeReductionPct >= 30.0) {
            return "수출입 거래가 일부 상쇄되어 자연 헤지 효과가 확인됩니다.";
        }
        return "통화별 순노출이 남아 있어 목표환율과 손실한도 기준 관리가 필요합니다.";
    }

    private record RateSnapshot(double currentRate, double previousRate) {
    }

    private static final class CurrencyExposure {
        private final String currency;
        private long exportAmount;
        private long importAmount;

        private CurrencyExposure(String currency) {
            this.currency = currency;
        }

        private String currency() {
            return currency;
        }

        private long exportAmount() {
            return exportAmount;
        }

        private long importAmount() {
            return importAmount;
        }

        private long netAmount() {
            return exportAmount - importAmount;
        }

        private void addExport(long amount) {
            exportAmount += amount;
        }

        private void addImport(long amount) {
            importAmount += amount;
        }
    }
}
