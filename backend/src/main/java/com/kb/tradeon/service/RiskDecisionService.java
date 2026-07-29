package com.kb.tradeon.service;

import com.kb.tradeon.domain.ManagedTrade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class RiskDecisionService {

    public RiskDecision decide(ManagedTrade trade, double currentRate, long estimatedLossKrw) {
        double targetAdversePct = targetAdversePct(trade, currentRate);
        double lossLimitUsagePct = lossLimitUsagePct(trade, estimatedLossKrw);
        boolean warningRateCrossed = warningRateCrossed(trade, currentRate);
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), trade.getSettlementDate());

        int score = riskScore(lossLimitUsagePct, warningRateCrossed, targetAdversePct, daysLeft);
        String status = statusFromScore(score, lossLimitUsagePct);
        return new RiskDecision(
                status,
                statusLabel(status),
                score,
                lossLimitUsagePct,
                targetAdversePct,
                daysLeft,
                warningRateCrossed,
                message(trade, status, estimatedLossKrw, lossLimitUsagePct, targetAdversePct, daysLeft),
                actions(trade, status, estimatedLossKrw, lossLimitUsagePct, daysLeft)
        );
    }

    private int riskScore(double lossLimitUsagePct, boolean warningRateCrossed, double targetAdversePct, long daysLeft) {
        int score = 0;

        if (lossLimitUsagePct >= 100.0) {
            score += 80;
        } else if (lossLimitUsagePct >= 85.0) {
            score += 50;
        } else if (lossLimitUsagePct >= 70.0) {
            score += 35;
        } else if (lossLimitUsagePct >= 40.0) {
            score += 15;
        }

        if (warningRateCrossed) {
            score += 35;
        }

        if (targetAdversePct >= 3.0) {
            score += 35;
        } else if (targetAdversePct >= 1.5) {
            score += 20;
        } else if (targetAdversePct > 0.0) {
            score += 10;
        }

        if (daysLeft <= 7) {
            score += 35;
        } else if (daysLeft <= 14) {
            score += 20;
        } else if (daysLeft <= 30) {
            score += 8;
        }

        return score;
    }

    private String statusFromScore(int score, double lossLimitUsagePct) {
        if (lossLimitUsagePct >= 100.0 || score >= 70) {
            return "risk";
        }
        if (score >= 35) {
            return "caution";
        }
        return "stable";
    }

    private boolean warningRateCrossed(ManagedTrade trade, double currentRate) {
        if (trade.getWarningRate() == null) {
            return false;
        }
        return "export".equals(trade.getTradeType())
                ? currentRate <= trade.getWarningRate()
                : currentRate >= trade.getWarningRate();
    }

    private double targetAdversePct(ManagedTrade trade, double currentRate) {
        if (trade.getTargetRate() == null || trade.getTargetRate() <= 0) {
            return 0.0;
        }

        double adverseMove = "export".equals(trade.getTradeType())
                ? trade.getTargetRate() - currentRate
                : currentRate - trade.getTargetRate();
        return round(Math.max(0.0, adverseMove / trade.getTargetRate() * 100.0));
    }

    private double lossLimitUsagePct(ManagedTrade trade, long estimatedLossKrw) {
        if (trade.getLossLimitKrw() == null || trade.getLossLimitKrw() <= 0) {
            return 0.0;
        }
        return round(estimatedLossKrw * 100.0 / trade.getLossLimitKrw());
    }

    private String statusLabel(String status) {
        return switch (status) {
            case "risk" -> "위험";
            case "caution" -> "주의";
            default -> "안정";
        };
    }

    private String message(
            ManagedTrade trade,
            String status,
            long estimatedLossKrw,
            double lossLimitUsagePct,
            double targetAdversePct,
            long daysLeft
    ) {
        String basis = "목표 대비 예상 손실 " + String.format("%,d", estimatedLossKrw)
                + "원, 손실한도 도달률 " + lossLimitUsagePct
                + "%, 목표 대비 불리한 환율 차이 " + targetAdversePct
                + "%, 결제일까지 " + Math.max(0, daysLeft) + "일 남았습니다.";
        if ("risk".equals(status)) {
            return "손실한도 또는 복합 위험 기준에 도달했습니다. " + basis;
        }
        if ("caution".equals(status)) {
            return "주의 기준에 진입했습니다. " + basis;
        }
        return "현재 설정한 관리 기준 안에서 유지되고 있습니다. " + basis;
    }

    private List<String> actions(
            ManagedTrade trade,
            String status,
            long estimatedLossKrw,
            double lossLimitUsagePct,
            long daysLeft
    ) {
        List<String> actions = new ArrayList<>();
        if ("risk".equals(status)) {
            actions.add("손실한도 초과 또는 위험 점수 상승 여부를 내부 담당자에게 공유하세요.");
            actions.add("선물환 또는 환변동보험 실행 가능 여부를 우선 확인하세요.");
            actions.add("미헤지 잔액을 줄이는 방향으로 헤지 비율 상향을 검토하세요.");
        } else if ("caution".equals(status)) {
            actions.add("선물환 견적과 환변동보험 가능 여부를 비교하세요.");
            actions.add("목표환율과 주의환율이 현재 시장 기준에 맞는지 재점검하세요.");
            if (lossLimitUsagePct >= 70.0) {
                actions.add("손실한도 도달률이 70% 이상이므로 실행 기준을 앞당겨 검토하세요.");
            } else if (daysLeft <= 14) {
                actions.add("결제일이 가까우므로 실행 상품과 만기일을 먼저 확인하세요.");
            }
        } else {
            actions.add("현재 환율과 목표환율 차이를 계속 모니터링하세요.");
            actions.add("목표환율 도달 시 환전 또는 헤지 실행을 준비하세요.");
        }

        if ("export".equals(trade.getTradeType())) {
            actions.add("수출계약서 또는 수출신용장 보유 여부를 확인하세요.");
        } else {
            actions.add("수입계약서의 결제 조건 확정 여부를 확인하세요.");
        }

        if (estimatedLossKrw > 0) {
            actions.add("현재 기준 예상 손실 " + String.format("%,d", estimatedLossKrw) + "원을 확인하세요.");
        }

        return actions;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public record RiskDecision(
            String status,
            String statusLabel,
            int score,
            double lossLimitUsagePct,
            double targetAdversePct,
            long daysLeft,
            boolean warningRateCrossed,
            String message,
            List<String> actions
    ) {
    }
}
