package com.kb.tradeon.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VolatilitySpikePredictor {

    private static final double INTERCEPT = -2.15;
    private static final double FIVE_DAY_MOVE_WEIGHT = 0.38;
    private static final double TREND_WEIGHT = 0.22;
    private static final double DAILY_VAR_WEIGHT = 0.31;

    public double predictSpikeProbabilityPct(List<Double> rates, double dailyVarPct) {
        if (rates == null || rates.size() < 6) {
            return 0.0;
        }

        double fiveDayAverageMovePct = averageAbsoluteDailyMovePct(rates, 5);
        double trendPct = trendPct(rates, 5);
        double score = INTERCEPT
                + FIVE_DAY_MOVE_WEIGHT * fiveDayAverageMovePct
                + TREND_WEIGHT * Math.abs(trendPct)
                + DAILY_VAR_WEIGHT * Math.abs(dailyVarPct);
        return round(sigmoid(score) * 100.0);
    }

    private double averageAbsoluteDailyMovePct(List<Double> rates, int days) {
        int end = rates.size() - 1;
        int start = Math.max(1, rates.size() - days);
        double total = 0.0;
        int count = 0;
        for (int index = start; index <= end; index++) {
            double previous = rates.get(index - 1);
            if (previous <= 0) {
                continue;
            }
            total += Math.abs((rates.get(index) - previous) / previous * 100.0);
            count++;
        }
        return count == 0 ? 0.0 : total / count;
    }

    private double trendPct(List<Double> rates, int days) {
        int lastIndex = rates.size() - 1;
        int firstIndex = Math.max(0, lastIndex - days);
        double first = rates.get(firstIndex);
        if (first <= 0) {
            return 0.0;
        }
        return (rates.get(lastIndex) - first) / first * 100.0;
    }

    private double sigmoid(double value) {
        return 1.0 / (1.0 + Math.exp(-value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
