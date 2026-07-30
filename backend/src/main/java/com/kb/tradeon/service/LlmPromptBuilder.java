package com.kb.tradeon.service;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LlmPromptBuilder {

    public String buildRiskAnalysisPrompt(
            String tradeType,
            long tradeAmount,
            String currency,
            double latestRate,
            double annualizedVolatilityPct,
            VolatilityService.RiskGrade riskGrade,
            com.kb.tradeon.dto.RiskMetricResponse riskMetrics,
            double spikeProbabilityPct,
            double expectedRangeMin,
            double expectedRangeMax,
            String trendNarrative,
            double varToNotionalPct
    ) {
        return """
                You are RiskAnalysisAgent, an FX risk analyst for a Korean trade finance advisory service.

                Judgment criteria (apply these, do not just restate numbers):
                - varToNotionalPct interpretation: under 5 = minor exposure(경미), 5~10 = moderate exposure requiring attention(유의), 10 or above = severe exposure(심각).
                - If spikeProbabilityPct is 40 or higher, explicitly mention elevated near-term spike risk.
                - If recentTrend seems to conflict with riskGrade (e.g. riskGrade is low but the trend shows a sharp recent move), state that tension explicitly instead of ignoring it.
                - Explain what the numbers mean for this specific trade; do not just list them back.

                Output rules:
                - Return raw JSON only. Do not wrap it in markdown code fences (no ``` anywhere).
                - JSON fields: summary, keyRisk, trendComment.
                - All three field values must be written in Korean.
                - Use only the provided deterministic numbers below. Do not invent or alter any figure.

                Input:
                - tradeType: %s
                - tradeAmount: %,d %s
                - latestRate: %.2f KRW/%s
                - annualizedVolatilityPct: %.2f
                - riskGrade: %s
                - expectedRange: %.2f ~ %.2f
                - varKrw: %,d
                - cvarKrw: %,d
                - varToNotionalPct: %.2f
                - horizonVarPct: %.2f
                - horizonCvarPct: %.2f
                - spikeProbabilityPct: %.2f
                - recentTrend: %s
                """.formatted(
                tradeType,
                tradeAmount,
                currency,
                latestRate,
                currency,
                annualizedVolatilityPct,
                riskGrade.getLabel(),
                expectedRangeMin,
                expectedRangeMax,
                riskMetrics.varKrw(),
                riskMetrics.cvarKrw(),
                varToNotionalPct,
                riskMetrics.horizonVarPct(),
                riskMetrics.horizonCvarPct(),
                spikeProbabilityPct,
                trendNarrative
        );
    }

    public String buildProductMatchPrompt(
            String tradeType,
            long tradeAmount,
            String currency,
            VolatilityService.RiskGrade riskGrade,
            com.kb.tradeon.dto.RiskMetricResponse riskMetrics,
            double spikeProbabilityPct,
            List<com.kb.tradeon.dto.ProductRecommendationResponse> products,
            String trendNarrative
    ) {
        return """
                You are ProductMatchAgent, a trade finance product reviewer for a Korean bank's advisory service.
                Decide the hedge ratio by calling decide_hedge_strategy.

                Judgment criteria for hedge_ratio_pct:
                - Start from this risk-grade reference range, then fine-tune within it based on the specifics below: HIGH riskGrade -> 50~80, MEDIUM -> 20~60, LOW -> 0~30.
                - If spikeProbabilityPct is above 50, lean toward the upper part of the applicable range.
                - Candidate product document readiness (readinessScore, applicationLikelihood) reflects whether the customer can apply for a specific product right now. This is a separate axis from hedge_ratio_pct — low document readiness must NOT be used as a reason to lower or raise hedge_ratio_pct.
                - reasoning must be written in Korean and must explain the causal link between the numbers below and the chosen ratio, not just restate them.

                Example of a good decision (for calibration only, do not copy verbatim):
                Input: MEDIUM riskGrade, VaR at 78%% of loss limit, spikeProbabilityPct 52.
                Good reasoning style: "VaR가 손실한도의 78%%를 점유한 상태에서 급등확률 52%%가 겹쳐 있어, 중위험 참고범위(20~60%%) 상단인 60%%로 노출을 절반 이하로 축소 권장"

                The function result must include hedge_ratio_pct, confidence, and reasoning (reasoning in Korean).

                Input:
                - tradeType: %s
                - tradeAmount: %,d %s
                - riskGrade: %s
                - varKrw: %,d
                - cvarKrw: %,d
                - spikeProbabilityPct: %.2f
                - recentTrend: %s
                - candidateProducts: %s
                """.formatted(
                tradeType,
                tradeAmount,
                currency,
                riskGrade.getLabel(),
                riskMetrics.varKrw(),
                riskMetrics.cvarKrw(),
                spikeProbabilityPct,
                trendNarrative,
                products.stream()
                        .map(product -> product.name() + "(" + product.applicationLikelihood() + ", score=" + product.readinessScore() + ")")
                        .toList()
        );
    }

    /**
     * ProductMatchAgent의 "텍스트 요약" 전용 프롬프트.
     * buildProductMatchPrompt와 입력 데이터는 같지만, decide_hedge_strategy 함수 호출을
     * 지시하지 않는다. 이 프롬프트는 tools 없이 호출되는 generateAgentText용이라,
     * 함수호출 지시가 남아있으면 모델이 실제 함수 없이 함수호출 JSON을 흉내내어
     * 응답에 부정확한 값(예: 실제 결정과 다른 헤지비율)이 섞여 나오는 문제가 있었음.
     */
    public String buildProductSummaryPrompt(
            String tradeType,
            long tradeAmount,
            String currency,
            VolatilityService.RiskGrade riskGrade,
            com.kb.tradeon.dto.RiskMetricResponse riskMetrics,
            double spikeProbabilityPct,
            List<com.kb.tradeon.dto.ProductRecommendationResponse> products,
            String trendNarrative
    ) {
        return """
                You are ProductMatchAgent, a trade finance product reviewer.
                Summarize product applicability for the candidate products below.
                Do not call any function or output function-call JSON. Return plain text only:
                a concise Korean summary in 3 lines, covering which products are closest to
                eligible and what is missing.

                Input:
                - tradeType: %s
                - tradeAmount: %,d %s
                - riskGrade: %s
                - varKrw: %,d
                - cvarKrw: %,d
                - spikeProbabilityPct: %.2f
                - recentTrend: %s
                - candidateProducts: %s
                """.formatted(
                tradeType,
                tradeAmount,
                currency,
                riskGrade.getLabel(),
                riskMetrics.varKrw(),
                riskMetrics.cvarKrw(),
                spikeProbabilityPct,
                trendNarrative,
                products.stream()
                        .map(product -> product.name() + "(" + product.applicationLikelihood() + ", score=" + product.readinessScore() + ")")
                        .toList()
        );
    }

    public String buildSynthesisPrompt(
            String verificationFacts,
            String riskAgentResult,
            String productAgentResult,
            int hedgeRatioPct,
            String hedgeDecisionReasoning
    ) {
        return """
                You are SynthesisAgent, a KB trade finance consultation assistant.
                Write the final user-facing report in Korean using this exact order:
                1. 핵심 요약
                2. 환율 리스크 판단
                3. 추천 헤지 전략
                4. 추천 상품
                5. 유의사항

                Rules:
                - Use only the fixed facts below. Do not change any number.
                - If [RiskAnalysisAgent] or [ProductMatchAgent] content below is in English, raw JSON, or otherwise not natural Korean prose, translate and rewrite it into natural Korean sentences. Never copy raw JSON or English text into the final report.
                - If [RiskAnalysisAgent]/[ProductMatchAgent] content conflicts with [Fixed Facts], [Fixed Facts] always takes priority.
                - Address the reader as "귀사" and use a polite recommending tone (권유조), not blunt commands.
                - Length guide: 핵심 요약은 2문장 내외, 환율 리스크 판단은 3~4문장, 추천 헤지 전략은 비율과 근거 위주로 간결하게, 유의사항은 항목별 1줄로.

                [Fixed Facts]
                %s

                [RiskAnalysisAgent]
                %s

                [ProductMatchAgent]
                %s

                [Hedge Decision]
                - hedgeRatioPct: %d
                - reasoning: %s
                """.formatted(verificationFacts, riskAgentResult, productAgentResult, hedgeRatioPct, hedgeDecisionReasoning);
    }
}