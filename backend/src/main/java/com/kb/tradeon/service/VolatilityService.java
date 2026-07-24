package com.kb.tradeon.service;

import org.springframework.stereotype.Service;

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
}
