package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.client.LlmClient;
import com.kb.tradeon.domain.ConsultHistory;
import com.kb.tradeon.domain.TradeFinanceProduct;
import com.kb.tradeon.dto.ProductEligibilityCriteria;
import com.kb.tradeon.dto.TradeRiskConsultRequest;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.repository.ConsultHistoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LlmReportServiceTest {

    @Test
    void fallbackReportIsReadableForDemoWithoutGeminiKey() {
        EcosClient ecosClient = mock(EcosClient.class);
        StrategyMatcher strategyMatcher = mock(StrategyMatcher.class);
        ConsultHistoryRepository consultHistoryRepository = mock(ConsultHistoryRepository.class);
        LlmClient llmClient = new LlmClient(
                WebClient.builder(),
                mock(HedgeScenarioTool.class),
                "",
                "gemini-3-flash-preview",
                "gemini-3.5-flash"
        );
        LlmReportService service = new LlmReportService(
                ecosClient,
                new VolatilityService(),
                strategyMatcher,
                new LlmPromptBuilder(),
                llmClient,
                consultHistoryRepository,
                new VolatilitySpikePredictor()
        );
        List<Double> rates = IntStream.range(0, 60)
                .mapToDouble(i -> 1470.0 + Math.sin(i / 4.0) * 12.0 + (i % 7) * 0.7)
                .boxed()
                .toList();
        when(ecosClient.fetchRecentDailyRates("USD", 60)).thenReturn(rates);
        when(strategyMatcher.matchHedgeStrategy(any(), any(Long.class)))
                .thenReturn(List.of("일일 환율 모니터링", "목표환율 도달 시 실행 준비"));
        when(strategyMatcher.matchProducts("export"))
                .thenReturn(List.of(new TradeFinanceProduct(
                        "수출환어음매입",
                        "export",
                        "수출신용장 또는 수출계약서 보유 시 이용 가능",
                        "수출대금을 결제일 이전에 미리 현금화하는 상품"
                )));
        when(consultHistoryRepository.save(any(ConsultHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TradeRiskConsultResponse response = service.generateReport(
                "export",
                100000L,
                ProductEligibilityCriteria.defaultCriteria()
        );

        assertThat(response.llmFallback()).isTrue();
        assertThat(response.report()).contains("수출 거래 100,000달러 기준");
        assertThat(response.report()).contains("추천 전략:\n- 일일 환율 모니터링");
        assertThat(response.report()).contains("4. 오늘 할 일\n1. 현재 환율과 목표환율 차이를 확인하세요.");
        assertThat(response.report()).doesNotContain("GEMINI_API_KEY", "LLM 보강 생략");
        assertThat(response.report()).doesNotContain("[일일 환율 모니터링");
        assertThat(response.riskMetrics()).isNotNull();
        assertThat(response.riskMetrics().varKrw()).isPositive();
        assertThat(response.riskMetrics().cvarKrw()).isGreaterThanOrEqualTo(response.riskMetrics().varKrw());
        assertThat(response.estimatedExposureKrw()).isEqualTo(response.riskMetrics().varKrw());
        assertThat(response.riskResponsePlan()).isNotEmpty();
        assertThat(response.spikeProbabilityPct()).isBetween(0.0, 100.0);
        assertThat(response.hedgeDecisionReasoning()).isNotBlank();
        assertThat(response.agentBreakdown()).extracting("agentName")
                .containsExactly("RiskAnalysisAgent", "ProductMatchAgent", "SynthesisAgent");
    }

    @Test
    void usesRequestedCurrencyForRiskReportRates() {
        EcosClient ecosClient = mock(EcosClient.class);
        StrategyMatcher strategyMatcher = mock(StrategyMatcher.class);
        ConsultHistoryRepository consultHistoryRepository = mock(ConsultHistoryRepository.class);
        LlmClient llmClient = new LlmClient(
                WebClient.builder(),
                mock(HedgeScenarioTool.class),
                "",
                "gemini-3-flash-preview",
                "gemini-3.5-flash"
        );
        LlmReportService service = new LlmReportService(
                ecosClient,
                new VolatilityService(),
                strategyMatcher,
                new LlmPromptBuilder(),
                llmClient,
                consultHistoryRepository,
                new VolatilitySpikePredictor()
        );
        List<Double> rates = IntStream.range(0, 60)
                .mapToDouble(i -> 9.7 + Math.sin(i / 4.0) * 0.08 + (i % 7) * 0.01)
                .boxed()
                .toList();
        when(ecosClient.fetchRecentDailyRates("JPY", 60)).thenReturn(rates);
        when(strategyMatcher.matchHedgeStrategy(any(), any(Long.class)))
                .thenReturn(List.of("일일 환율 모니터링"));
        when(strategyMatcher.matchProducts("import")).thenReturn(List.of());
        when(consultHistoryRepository.save(any(ConsultHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TradeRiskConsultResponse response = service.generateReport(
                "import",
                8_000_000L,
                "JPY",
                ProductEligibilityCriteria.defaultCriteria()
        );

        assertThat(response.currency()).isEqualTo("JPY");
        assertThat(response.latestRate()).isLessThan(20.0);
        assertThat(response.recentRates()).hasSize(30);
        assertThat(response.recentRates()).allMatch(rate -> rate < 20.0);
        assertThat(response.report()).contains("JPY/KRW");
        assertThat(response.riskMetrics().horizonDays()).isPositive();
    }

    @Test
    void reducesHedgeRatioWhenVarIsWellBelowLossLimit() {
        EcosClient ecosClient = mock(EcosClient.class);
        StrategyMatcher strategyMatcher = mock(StrategyMatcher.class);
        ConsultHistoryRepository consultHistoryRepository = mock(ConsultHistoryRepository.class);
        LlmClient llmClient = new LlmClient(
                WebClient.builder(),
                mock(HedgeScenarioTool.class),
                "",
                "gemini-3-flash-preview",
                "gemini-3.5-flash"
        );
        LlmReportService service = new LlmReportService(
                ecosClient,
                new VolatilityService(),
                strategyMatcher,
                new LlmPromptBuilder(),
                llmClient,
                consultHistoryRepository,
                new VolatilitySpikePredictor()
        );
        List<Double> rates = IntStream.range(0, 60)
                .mapToDouble(i -> 1480.0 + Math.sin(i / 5.0) * 2.0)
                .boxed()
                .toList();
        when(ecosClient.fetchRecentDailyRates("USD", 60)).thenReturn(rates);
        when(strategyMatcher.matchHedgeStrategy(any(), any(Long.class))).thenReturn(List.of());
        when(strategyMatcher.matchProducts("export")).thenReturn(List.of());
        when(consultHistoryRepository.save(any(ConsultHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TradeRiskConsultResponse response = service.generateReport(new TradeRiskConsultRequest(
                "export",
                100000L,
                "USD",
                null,
                100_000_000L,
                true,
                false,
                true,
                true,
                true,
                false,
                true,
                false
        ));

        assertThat(response.recommendedHedgeRatioPct()).isEqualTo(0);
    }
}
