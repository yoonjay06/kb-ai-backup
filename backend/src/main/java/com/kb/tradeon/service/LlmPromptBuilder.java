package com.kb.tradeon.service;

import com.kb.tradeon.domain.TradeFinanceProduct;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LlmPromptBuilder {

    public String buildRecommendationPrompt(
            String tradeType,
            long tradeAmount,
            String currency,
            List<Double> rates,
            double annualizedVolatilityPct,
            VolatilityService.RiskGrade riskGrade,
            List<String> hedgeStrategies,
            List<TradeFinanceProduct> products
    ) {
        double latestRate = rates.get(rates.size() - 1);

        return """
                너는 KB 무역금융 상담 보조 AI다.
                아래 결정론적 계산 결과는 반드시 사실로 유지하고, 임의로 수치를 바꾸지 마라.
                위험 등급이 중위험 또는 고위험이면 simulate_hedge_scenarios 함수를 호출해 시나리오 정보를 보강해라.
                저위험이면 함수 호출 없이 기본 계산 결과만 요약해도 된다.

                [입력]
                - 거래 유형: %s
                - 거래 금액: %d %s
                - 최신 %s/KRW 환율: %.2f
                - 환율 데이터 수: %d
                - 연환산 변동성: %.2f%%
                - 위험 등급: %s
                - 기본 헤지 전략: %s
                - 기본 추천 상품: %s

                [출력 형식]
                1. 핵심 요약
                2. 환율 리스크 판단
                3. 추천 헤지 전략
                4. 추천 무역금융상품
                5. 유의사항
                """.formatted(
                tradeType,
                tradeAmount,
                currency,
                currency,
                latestRate,
                rates.size(),
                annualizedVolatilityPct,
                riskGrade.getLabel(),
                hedgeStrategies,
                products.stream().map(TradeFinanceProduct::getName).toList()
        );
    }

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
            String trendNarrative
    ) {
        return """
                You are RiskAnalysisAgent, an FX risk analyst.
                Use only the provided deterministic numbers. Do not invent or alter figures.
                Return a concise JSON object with fields: summary, keyRisk, trendComment.

                Input:
                - tradeType: %s
                - tradeAmount: %,d %s
                - latestRate: %.2f KRW/%s
                - annualizedVolatilityPct: %.2f
                - riskGrade: %s
                - expectedRange: %.2f ~ %.2f
                - varKrw: %,d
                - cvarKrw: %,d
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
                You are ProductMatchAgent, a trade finance product reviewer.
                Review candidate products and document readiness, then decide the hedge ratio by calling decide_hedge_strategy.
                The function result must include hedge_ratio_pct, confidence, and reasoning.
                If you also return text, summarize product applicability in 3 lines.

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
                - Use only the fixed facts below.
                - Do not change numbers.
                - Keep body text concise and practical.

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