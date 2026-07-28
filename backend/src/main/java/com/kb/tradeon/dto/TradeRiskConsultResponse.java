package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "무역 환리스크 상담 응답")
public record TradeRiskConsultResponse(
        @Schema(description = "상담 이력 ID", example = "1")
        Long consultHistoryId,

        @Schema(description = "거래 유형", example = "export")
        String tradeType,

        @Schema(description = "거래 금액", example = "100000")
        long tradeAmount,

        @Schema(description = "결제 통화", example = "USD")
        String currency,

        @Schema(description = "최신 결제통화/KRW 환율", example = "1480.9")
        double latestRate,

        @Schema(description = "연환산 변동성(%)", example = "8.9")
        double annualizedVolatilityPct,

        @Schema(description = "위험 등급", example = "중위험")
        String riskGrade,

        @Schema(description = "1개월 예상 하단 환율", example = "1442.83")
        double expectedRangeMin,

        @Schema(description = "1개월 예상 상단 환율", example = "1518.97")
        double expectedRangeMax,

        @Schema(description = "최근 환율 데이터")
        List<Double> recentRates,

        @Schema(description = "예상 환리스크 노출액(KRW)", example = "3807000")
        long estimatedExposureKrw,

        @Schema(description = "Historical VaR/CVaR 기반 리스크 정량 지표")
        RiskMetricResponse riskMetrics,

        @Schema(description = "권장 헤지 비율(%)", example = "50")
        int recommendedHedgeRatioPct,

        @Schema(description = "오늘 실행할 액션 목록")
        List<String> actionItems,

        @Schema(description = "기본 추천 헤지 전략")
        List<String> recommendedStrategies,

        @Schema(description = "추천 무역금융상품")
        List<ProductRecommendationResponse> recommendedProducts,

        @Schema(description = "LLM fallback 사용 여부", example = "false")
        boolean llmFallback,

        @Schema(description = "헤지 비율별 손익 시나리오 비교")
        List<HedgeScenarioResponse> hedgeScenarios,

        @Schema(description = "결제일까지의 리스크 대응 플랜")
        List<RiskResponsePlanStepResponse> riskResponsePlan,

        @Schema(description = "LLM이 호출한 도구 목록")
        List<String> llmToolCalls,

        @Schema(description = "최종 상담 리포트")
        String report
) {
}
