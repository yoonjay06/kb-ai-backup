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
}
