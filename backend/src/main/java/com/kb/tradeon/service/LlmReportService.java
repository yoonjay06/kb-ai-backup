package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.client.LlmClient;
import com.kb.tradeon.client.LlmClient.LlmGenerationResult;
import com.kb.tradeon.domain.ConsultHistory;
import com.kb.tradeon.domain.TradeFinanceProduct;
import com.kb.tradeon.dto.ProductRecommendationResponse;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.repository.ConsultHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LlmReportService {

    private static final Logger log = LoggerFactory.getLogger(LlmReportService.class);

    private final EcosClient ecosClient;
    private final VolatilityService volatilityService;
    private final StrategyMatcher strategyMatcher;
    private final LlmPromptBuilder promptBuilder;
    private final LlmClient llmClient;
    private final ConsultHistoryRepository consultHistoryRepository;

    public LlmReportService(
            EcosClient ecosClient,
            VolatilityService volatilityService,
            StrategyMatcher strategyMatcher,
            LlmPromptBuilder promptBuilder,
            LlmClient llmClient,
            ConsultHistoryRepository consultHistoryRepository
    ) {
        this.ecosClient = ecosClient;
        this.volatilityService = volatilityService;
        this.strategyMatcher = strategyMatcher;
        this.promptBuilder = promptBuilder;
        this.llmClient = llmClient;
        this.consultHistoryRepository = consultHistoryRepository;
    }

    public TradeRiskConsultResponse generateReport(String tradeType, long tradeAmount) {
        log.info("trade risk consult started. tradeType={}, tradeAmount={}", tradeType, tradeAmount);

        List<Double> rates = ecosClient.fetchRecentDailyRates(60);
        double volatility = volatilityService.calculateAnnualizedVolatility(rates);
        VolatilityService.RiskGrade riskGrade = volatilityService.determineRiskGrade(volatility);
        List<String> strategies = strategyMatcher.matchHedgeStrategy(riskGrade, tradeAmount);
        List<TradeFinanceProduct> products = strategyMatcher.matchProducts(tradeType);

        String fallbackReport = buildFallbackReport(tradeType, tradeAmount, rates, volatility, riskGrade, strategies, products);
        String prompt = promptBuilder.buildRecommendationPrompt(
                tradeType,
                tradeAmount,
                rates,
                volatility,
                riskGrade,
                strategies,
                products
        );

        LlmGenerationResult llmResult = llmClient.generateReport(prompt, fallbackReport);
        List<ProductRecommendationResponse> productResponses = products.stream()
                .map(ProductRecommendationResponse::from)
                .toList();
        double roundedVolatility = Math.round(volatility * 100) / 100.0;

        ConsultHistory history = consultHistoryRepository.save(new ConsultHistory(
                tradeType,
                tradeAmount,
                rates.get(rates.size() - 1),
                roundedVolatility,
                riskGrade.getLabel(),
                String.join(", ", strategies),
                String.join(", ", productResponses.stream().map(ProductRecommendationResponse::name).toList()),
                llmResult.fallback(),
                String.join(", ", llmResult.toolCalls()),
                llmResult.text()
        ));

        log.info(
                "trade risk consult completed. historyId={}, riskGrade={}, llmFallback={}, toolCalls={}",
                history.getId(),
                riskGrade.getLabel(),
                llmResult.fallback(),
                llmResult.toolCalls()
        );

        return new TradeRiskConsultResponse(
                history.getId(),
                tradeType,
                tradeAmount,
                rates.get(rates.size() - 1),
                roundedVolatility,
                riskGrade.getLabel(),
                strategies,
                productResponses,
                llmResult.fallback(),
                llmResult.toolCalls(),
                llmResult.text()
        );
    }

    private String buildFallbackReport(
            String tradeType,
            long tradeAmount,
            List<Double> rates,
            double volatility,
            VolatilityService.RiskGrade riskGrade,
            List<String> strategies,
            List<TradeFinanceProduct> products
    ) {
        return """
                1. 핵심 요약
                %s 거래 %d 기준, 최신 USD/KRW 환율은 %.2f이며 위험 등급은 %s입니다.

                2. 환율 리스크 판단
                최근 %d개 환율 데이터 기준 연환산 변동성은 %.2f%%입니다.

                3. 추천 헤지 전략
                %s

                4. 추천 무역금융상품
                %s

                5. 유의사항
                본 결과는 현재 수집된 환율 데이터와 기본 매칭 규칙에 따른 참고용 결과입니다.
                """.formatted(
                tradeType,
                tradeAmount,
                rates.get(rates.size() - 1),
                riskGrade.getLabel(),
                rates.size(),
                volatility,
                strategies,
                products.stream().map(TradeFinanceProduct::getName).toList()
        );
    }
}
