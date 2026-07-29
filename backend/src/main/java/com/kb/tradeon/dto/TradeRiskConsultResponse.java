package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Trade risk consult response")
public record TradeRiskConsultResponse(
        @Schema(description = "Consult history ID", example = "1")
        Long consultHistoryId,

        @Schema(description = "Trade type", example = "export")
        String tradeType,

        @Schema(description = "Trade amount", example = "100000")
        long tradeAmount,

        @Schema(description = "Settlement currency", example = "USD")
        String currency,

        @Schema(description = "Latest currency/KRW exchange rate", example = "1480.9")
        double latestRate,

        @Schema(description = "Annualized volatility (%)", example = "8.9")
        double annualizedVolatilityPct,

        @Schema(description = "Risk grade", example = "medium")
        String riskGrade,

        @Schema(description = "Expected range minimum", example = "1442.83")
        double expectedRangeMin,

        @Schema(description = "Expected range maximum", example = "1518.97")
        double expectedRangeMax,

        @Schema(description = "Recent exchange rates")
        List<Double> recentRates,

        @Schema(description = "Estimated risk exposure in KRW", example = "3807000")
        long estimatedExposureKrw,

        @Schema(description = "Historical VaR/CVaR metrics")
        RiskMetricResponse riskMetrics,

        @Schema(description = "Recommended hedge ratio (%)", example = "50")
        int recommendedHedgeRatioPct,

        @Schema(description = "Action items")
        List<String> actionItems,

        @Schema(description = "Recommended strategies")
        List<String> recommendedStrategies,

        @Schema(description = "Recommended trade finance products")
        List<ProductRecommendationResponse> recommendedProducts,

        @Schema(description = "Whether LLM fallback was used", example = "false")
        boolean llmFallback,

        @Schema(description = "Hedge scenarios")
        List<HedgeScenarioResponse> hedgeScenarios,

        @Schema(description = "Risk response plan")
        List<RiskResponsePlanStepResponse> riskResponsePlan,

        @Schema(description = "Volatility spike probability in the next 5 days (%)", example = "18.4")
        double spikeProbabilityPct,

        @Schema(description = "Hedge ratio decision reasoning")
        String hedgeDecisionReasoning,

        @Schema(description = "Multi-agent step summaries")
        List<AgentBreakdownResponse> agentBreakdown,

        @Schema(description = "LLM tool calls")
        List<String> llmToolCalls,

        @Schema(description = "Final consult report")
        String report
) {
}
