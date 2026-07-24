package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.dto.ManagedTradeRequest;
import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.repository.ManagedTradeRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ManagedTradeService {

    private final ManagedTradeRepository managedTradeRepository;
    private final EcosClient ecosClient;

    public ManagedTradeService(ManagedTradeRepository managedTradeRepository, EcosClient ecosClient) {
        this.managedTradeRepository = managedTradeRepository;
        this.ecosClient = ecosClient;
    }

    public ManagedTradeResponse create(ManagedTradeRequest request) {
        ManagedTrade trade = managedTradeRepository.save(new ManagedTrade(
                request.tradeType(),
                request.country(),
                request.currency(),
                request.tradeAmount(),
                request.settlementDate(),
                request.targetRate(),
                request.warningRate(),
                request.lossLimitKrw()
        ));
        return toResponse(trade);
    }

    public List<ManagedTradeResponse> findRecent() {
        return managedTradeRepository.findTop20ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ManagedTradeStatusResponse getStatus(Long id) {
        ManagedTrade trade = managedTradeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("관리 거래를 찾을 수 없습니다. id=" + id));

        double currentRate = latestRate();
        return buildStatus(trade, currentRate);
    }

    public List<ManagedTradeStatusResponse> findRecentStatuses() {
        double currentRate = latestRate();
        return managedTradeRepository.findTop20ByOrderByCreatedAtDesc()
                .stream()
                .sorted(Comparator.comparing(ManagedTrade::getSettlementDate))
                .map(trade -> buildStatus(trade, currentRate))
                .toList();
    }

    private ManagedTradeStatusResponse buildStatus(ManagedTrade trade, double currentRate) {
        long expectedKrwAmount = Math.round(trade.getTradeAmount() * currentRate);
        long estimatedLoss = estimateLoss(trade, currentRate);
        String status = determineStatus(trade, currentRate, estimatedLoss);
        List<String> actions = buildActions(trade, status, currentRate, estimatedLoss);

        return new ManagedTradeStatusResponse(
                trade.getId(),
                trade.getTradeType(),
                trade.getCountry(),
                trade.getCurrency(),
                trade.getTradeAmount(),
                trade.getSettlementDate(),
                round(currentRate),
                expectedKrwAmount,
                status,
                statusLabel(status),
                statusMessage(trade, status, estimatedLoss),
                estimatedLoss,
                actions
        );
    }

    private double latestRate() {
        List<Double> rates = ecosClient.fetchRecentDailyRates(14);
        return rates.get(rates.size() - 1);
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

    private String statusMessage(ManagedTrade trade, String status, long estimatedLoss) {
        if ("risk".equals(status)) {
            return "설정한 손실 한도에 도달했거나 초과했습니다.";
        }
        if ("caution".equals(status)) {
            return "결제일이 가까워졌거나 주의 환율 구간에 진입했습니다.";
        }
        return "현재는 설정한 기준 안에서 관리되고 있습니다.";
    }

    private List<String> buildActions(ManagedTrade trade, String status, double currentRate, long estimatedLoss) {
        List<String> actions = new ArrayList<>();
        if ("risk".equals(status)) {
            actions.add("선물환 견적을 우선 확인하세요.");
            actions.add("환변동보험 가입 가능 여부를 즉시 확인하세요.");
        } else if ("caution".equals(status)) {
            actions.add("목표환율과 결제예정일을 기준으로 헤지 비율을 점검하세요.");
            actions.add("계약서/인보이스 등 상품 상담 서류를 준비하세요.");
        } else {
            actions.add("현재 환율을 모니터링하고 목표환율 이탈 여부를 확인하세요.");
        }

        if ("export".equals(trade.getTradeType())) {
            actions.add("수출대금 수령일에 맞춘 선물환 만기를 검토하세요.");
        } else {
            actions.add("수입대금 지급일 기준 환율 상승 리스크를 점검하세요.");
        }

        if (estimatedLoss > 0) {
            actions.add("현재 기준 예상 손실 " + String.format("%,d", estimatedLoss) + "원을 내부 공유하세요.");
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
}
