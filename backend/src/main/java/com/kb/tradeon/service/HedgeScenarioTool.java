package com.kb.tradeon.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class HedgeScenarioTool {

    private final VolatilityService volatilityService;

    public HedgeScenarioTool(VolatilityService volatilityService) {
        this.volatilityService = volatilityService;
    }

    public Map<String, Object> simulateHedgeScenarios(Map<String, Object> args) {
        double currentRate = toDouble(args.get("currentRate"));
        double annualizedVolatilityPct = toDouble(args.get("annualizedVolatilityPct"));
        long tradeAmount = Math.round(toDouble(args.get("tradeAmount")));
        String tradeType = String.valueOf(args.getOrDefault("tradeType", "export"));

        double monthlyMovePct = annualizedVolatilityPct / Math.sqrt(12.0);
        Map<String, Object> adverse = simulateScenario("adverse", currentRate, monthlyMovePct, tradeAmount, tradeType);
        Map<String, Object> neutral = simulateScenario("neutral", currentRate, 0.0, tradeAmount, tradeType);
        Map<String, Object> favorable = simulateScenario("favorable", currentRate, -monthlyMovePct, tradeAmount, tradeType);

        List<Double> scenarioRates = List.of(
                currentRate,
                (double) adverse.get("expectedRate"),
                (double) neutral.get("expectedRate"),
                (double) favorable.get("expectedRate")
        );
        double scenarioVolatility = volatilityService.calculateAnnualizedVolatility(scenarioRates);
        VolatilityService.RiskGrade scenarioRiskGrade = volatilityService.determineRiskGrade(scenarioVolatility);

        return Map.of(
                "basis", "1개월 예상 환율 이동폭을 연환산 변동성 / sqrt(12)로 단순 환산",
                "tradeType", tradeType,
                "tradeAmount", tradeAmount,
                "currentRate", round(currentRate),
                "monthlyMovePct", round(monthlyMovePct),
                "scenarioRiskGrade", scenarioRiskGrade.getLabel(),
                "scenarios", List.of(adverse, neutral, favorable)
        );
    }

    private Map<String, Object> simulateScenario(
            String name,
            double currentRate,
            double rateMovePct,
            long tradeAmount,
            String tradeType
    ) {
        double expectedRate = currentRate * (1 + rateMovePct / 100.0);
        double pnl = "export".equalsIgnoreCase(tradeType)
                ? (expectedRate - currentRate) * tradeAmount
                : (currentRate - expectedRate) * tradeAmount;

        return Map.of(
                "name", name,
                "rateMovePct", round(rateMovePct),
                "expectedRate", round(expectedRate),
                "estimatedKrwImpact", Math.round(pnl)
        );
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(String.valueOf(value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
