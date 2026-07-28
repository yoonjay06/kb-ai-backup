package com.kb.tradeon.service;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class VolatilityService {

    private static final double TRADING_DAYS_PER_YEAR = 252.0;
    private static final double LOW_RISK_THRESHOLD = 8.0;
    private static final double MEDIUM_RISK_THRESHOLD = 15.0;

    public double calculateAnnualizedVolatility(List<Double> dailyRates) {
        if (dailyRates == null || dailyRates.size() < 2) {
            throw new IllegalArgumentException("변동성 계산에는 최소 2개 이상의 환율 데이터가 필요합니다.");
        }

        List<Double> dailyReturns = calculateDailyReturns(dailyRates);
        double stdDev = calculateStandardDeviation(dailyReturns);

        return stdDev * Math.sqrt(TRADING_DAYS_PER_YEAR);
    }

    public VarCvarMetrics calculateHistoricalVarCvar(
            List<Double> dailyRates,
            String tradeType,
            long tradeAmount,
            double latestRate,
            int horizonDays
    ) {
        if (dailyRates == null || dailyRates.size() < 2) {
            int boundedHorizonDays = Math.max(1, Math.min(horizonDays, 365));
            int horizonTradingDays = Math.max(1, (int) Math.round(boundedHorizonDays * 5.0 / 7.0));
            return new VarCvarMetrics(95, boundedHorizonDays, horizonTradingDays, 0.0, 0.0, 0.0, 0.0, 0L, 0L);
        }

        List<Double> adverseReturns = calculateDailyReturns(dailyRates)
                .stream()
                .map(dailyReturn -> "export".equals(tradeType) ? -dailyReturn : dailyReturn)
                .sorted(Comparator.naturalOrder())
                .toList();

        int percentileIndex = Math.max(0, (int) Math.ceil(adverseReturns.size() * 0.95) - 1);
        double dailyVarPct = Math.max(0.0, adverseReturns.get(percentileIndex));
        List<Double> tailLosses = adverseReturns.stream()
                .filter(value -> value >= dailyVarPct)
                .toList();
        double dailyCvarPct = Math.max(0.0, tailLosses.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(dailyVarPct));

        int boundedHorizonDays = Math.max(1, Math.min(horizonDays, 365));
        int horizonTradingDays = Math.max(1, (int) Math.round(boundedHorizonDays * 5.0 / 7.0));
        double scale = Math.sqrt(horizonTradingDays);
        double horizonVarPct = dailyVarPct * scale;
        double horizonCvarPct = dailyCvarPct * scale;
        double notionalKrw = tradeAmount * latestRate;

        return new VarCvarMetrics(
                95,
                boundedHorizonDays,
                horizonTradingDays,
                round(dailyVarPct),
                round(dailyCvarPct),
                round(horizonVarPct),
                round(horizonCvarPct),
                Math.round(notionalKrw * horizonVarPct / 100.0),
                Math.round(notionalKrw * horizonCvarPct / 100.0)
        );
    }

    private List<Double> calculateDailyReturns(List<Double> dailyRates) {
        return java.util.stream.IntStream.range(1, dailyRates.size())
                .mapToObj(i -> {
                    double today = dailyRates.get(i);
                    double yesterday = dailyRates.get(i - 1);
                    return (today - yesterday) / yesterday * 100;
                })
                .toList();
    }

    private double calculateStandardDeviation(List<Double> values) {
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0.0);
        return Math.sqrt(variance);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public RiskGrade determineRiskGrade(double annualizedVolatilityPct) {
        if (annualizedVolatilityPct <= LOW_RISK_THRESHOLD) {
            return RiskGrade.LOW;
        } else if (annualizedVolatilityPct <= MEDIUM_RISK_THRESHOLD) {
            return RiskGrade.MEDIUM;
        } else {
            return RiskGrade.HIGH;
        }
    }

    public enum RiskGrade {
        LOW("저위험"),
        MEDIUM("중위험"),
        HIGH("고위험");

        private final String label;

        RiskGrade(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record VarCvarMetrics(
            int confidenceLevelPct,
            int horizonDays,
            int horizonTradingDays,
            double dailyVarPct,
            double dailyCvarPct,
            double horizonVarPct,
            double horizonCvarPct,
            long varKrw,
            long cvarKrw
    ) {
    }
}
