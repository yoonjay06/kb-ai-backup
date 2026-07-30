package com.kb.tradeon.service;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.client.LlmClient;
import com.kb.tradeon.client.LlmClient.HedgeDecisionResult;
import com.kb.tradeon.client.LlmClient.LlmGenerationResult;
import com.kb.tradeon.domain.ConsultHistory;
import com.kb.tradeon.domain.TradeFinanceProduct;
import com.kb.tradeon.dto.AgentBreakdownResponse;
import com.kb.tradeon.dto.HedgeScenarioResponse;
import com.kb.tradeon.dto.ProductRecommendationResponse;
import com.kb.tradeon.dto.ProductEligibilityCriteria;
import com.kb.tradeon.dto.RiskMetricResponse;
import com.kb.tradeon.dto.RiskResponsePlanStepResponse;
import com.kb.tradeon.dto.TradeRiskConsultRequest;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.repository.ConsultHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

@Service
public class LlmReportService {

    private static final Logger log = LoggerFactory.getLogger(LlmReportService.class);
    private static final int HIGH_RISK_HEDGE_FLOOR_PCT = 50;
    private static final int MEDIUM_RISK_HEDGE_FLOOR_PCT = 20;

    private final EcosClient ecosClient;
    private final VolatilityService volatilityService;
    private final StrategyMatcher strategyMatcher;
    private final LlmPromptBuilder promptBuilder;
    private final LlmClient llmClient;
    private final ConsultHistoryRepository consultHistoryRepository;
    private final VolatilitySpikePredictor spikePredictor;

    public LlmReportService(
            EcosClient ecosClient,
            VolatilityService volatilityService,
            StrategyMatcher strategyMatcher,
            LlmPromptBuilder promptBuilder,
            LlmClient llmClient,
            ConsultHistoryRepository consultHistoryRepository,
            VolatilitySpikePredictor spikePredictor
    ) {
        this.ecosClient = ecosClient;
        this.volatilityService = volatilityService;
        this.strategyMatcher = strategyMatcher;
        this.promptBuilder = promptBuilder;
        this.llmClient = llmClient;
        this.consultHistoryRepository = consultHistoryRepository;
        this.spikePredictor = spikePredictor;
    }

    public TradeRiskConsultResponse generateReport(String tradeType, long tradeAmount) {
        return generateReport(tradeType, tradeAmount, "USD", ProductEligibilityCriteria.defaultCriteria());
    }

    public TradeRiskConsultResponse generateReport(TradeRiskConsultRequest request) {
        ProductEligibilityCriteria criteria = ProductEligibilityCriteria.from(
                request.hasContract(),
                request.hasLetterOfCredit(),
                request.settlementDateConfirmed(),
                request.sme(),
                request.settlementDate(),
                request.paymentMethodConfirmed(),
                request.repeatTrade(),
                request.buyerCreditStable(),
                request.collateralAvailable()
        );
        return generateReport(request.tradeType(), request.tradeAmount(), normalizeCurrency(request.currency()), criteria, request.lossLimitKrw());
    }

    public TradeRiskConsultResponse generateReport(String tradeType, long tradeAmount, ProductEligibilityCriteria criteria) {
        return generateReport(tradeType, tradeAmount, "USD", criteria);
    }

    public TradeRiskConsultResponse generateReport(String tradeType, long tradeAmount, String currency, ProductEligibilityCriteria criteria) {
        return generateReport(tradeType, tradeAmount, currency, criteria, null);
    }

    private TradeRiskConsultResponse generateReport(
            String tradeType,
            long tradeAmount,
            String currency,
            ProductEligibilityCriteria criteria,
            Long lossLimitKrw
    ) {
        String normalizedCurrency = normalizeCurrency(currency);
        log.info("trade risk consult started. tradeType={}, currency={}, tradeAmount={}", tradeType, normalizedCurrency, tradeAmount);

        List<Double> rates = ecosClient.fetchRecentDailyRates(normalizedCurrency, 60);
        double latestRate = rates.get(rates.size() - 1);
        String trendNarrative = buildTrendNarrative(rates);
        double volatility = volatilityService.calculateAnnualizedVolatility(rates);
        VolatilityService.RiskGrade riskGrade = volatilityService.determineRiskGrade(volatility);
        List<String> strategies = strategyMatcher.matchHedgeStrategy(riskGrade, tradeAmount);
        List<TradeFinanceProduct> products = strategyMatcher.matchProducts(tradeType);
        double roundedVolatility = round(volatility);
        double monthlyMovePct = volatility / Math.sqrt(12.0);
        double rangeOffset = latestRate * monthlyMovePct / 100.0;
        double expectedRangeMin = round(latestRate - rangeOffset);
        double expectedRangeMax = round(latestRate + rangeOffset);
        VolatilityService.VarCvarMetrics varCvar = volatilityService.calculateHistoricalVarCvar(
                rates,
                tradeType,
                tradeAmount,
                latestRate,
                criteria.daysUntilSettlementOrDefault()
        );
        RiskMetricResponse riskMetrics = new RiskMetricResponse(
                varCvar.confidenceLevelPct(),
                varCvar.horizonDays(),
                varCvar.horizonTradingDays(),
                varCvar.dailyVarPct(),
                varCvar.dailyCvarPct(),
                varCvar.horizonVarPct(),
                varCvar.horizonCvarPct(),
                varCvar.varKrw(),
                varCvar.cvarKrw()
        );
        long estimatedExposureKrw = varCvar.varKrw();
        double spikeProbabilityPct = spikePredictor.predictSpikeProbabilityPct(rates);
        int fallbackHedgeRatioPct = recommendedHedgeRatio(riskGrade, tradeAmount, riskMetrics, lossLimitKrw);
        List<ProductRecommendationResponse> productResponses = products.stream()
                .map(product -> ProductRecommendationResponse.from(product, criteria))
                .toList();
        LlmGenerationResult riskAgentResult = llmClient.generateAgentText(
                promptBuilder.buildRiskAnalysisPrompt(
                        tradeType,
                        tradeAmount,
                        normalizedCurrency,
                        latestRate,
                        roundedVolatility,
                        riskGrade,
                        riskMetrics,
                        spikeProbabilityPct,
                        expectedRangeMin,
                        expectedRangeMax,
                        trendNarrative
                ),
                fallbackRiskAgentSummary(riskGrade, riskMetrics, spikeProbabilityPct)
        );
        String productPrompt = promptBuilder.buildProductMatchPrompt(
                tradeType,
                tradeAmount,
                normalizedCurrency,
                riskGrade,
                riskMetrics,
                spikeProbabilityPct,
                productResponses,
                trendNarrative
        );
        HedgeDecisionResult hedgeDecision = llmClient.decideHedgeStrategy(
                productPrompt,
                fallbackHedgeRatioPct,
                fallbackHedgeReasoning(riskGrade, riskMetrics, lossLimitKrw, fallbackHedgeRatioPct)
        );
        // 가드레일까지 적용한 "최종 확정값"을 먼저 계산해둔다.
        // 아래 productAgentResult의 fallback 요약이 이 최종값과 다른 숫자를 보여주면
        // (예: 결정된 헤지비율은 50%인데 요약엔 40%가 찍힘) 화면상 숫자가 어긋나 보이는
        // 문제가 있었어서, 순서를 앞으로 옮기고 이 확정값을 그대로 재사용한다.
        HedgeGuardrailResult guardedHedge = applyHedgeRatioFloor(hedgeDecision, riskGrade);
        int hedgeRatioPct = guardedHedge.hedgeRatioPct();
        String hedgeDecisionReasoning = guardedHedge.reasoning();
        LlmGenerationResult productAgentResult = llmClient.generateAgentText(
                promptBuilder.buildProductSummaryPrompt(
                        tradeType,
                        tradeAmount,
                        normalizedCurrency,
                        riskGrade,
                        riskMetrics,
                        spikeProbabilityPct,
                        productResponses,
                        trendNarrative
                ),
                fallbackProductAgentSummary(productResponses, hedgeRatioPct)
        );
        List<String> actionItems = buildActionItems(tradeType, riskGrade, hedgeRatioPct);
        List<RiskResponsePlanStepResponse> riskResponsePlan = buildRiskResponsePlan(
                tradeType,
                riskGrade,
                hedgeRatioPct,
                criteria.daysUntilSettlementOrDefault(),
                riskMetrics
        );

        String fallbackReport = buildFallbackReport(
                tradeType,
                tradeAmount,
                normalizedCurrency,
                rates,
                volatility,
                riskGrade,
                strategies,
                products,
                expectedRangeMin,
                expectedRangeMax,
                estimatedExposureKrw,
                riskMetrics,
                hedgeRatioPct,
                actionItems
        );
        String verificationFacts = buildVerificationFacts(
                tradeType,
                tradeAmount,
                normalizedCurrency,
                rates,
                roundedVolatility,
                riskGrade,
                expectedRangeMin,
                expectedRangeMax,
                estimatedExposureKrw,
                riskMetrics,
                hedgeRatioPct,
                actionItems,
                strategies,
                productResponses,
                riskResponsePlan,
                spikeProbabilityPct,
                hedgeDecisionReasoning
        );
        String prompt = promptBuilder.buildRecommendationPrompt(
                tradeType,
                tradeAmount,
                normalizedCurrency,
                rates,
                volatility,
                riskGrade,
                strategies,
                products
        ) + "\n\n[검증 기준 사실]\n" + verificationFacts + "\n위 숫자와 추천 항목은 반드시 그대로 사용하세요.";

        prompt = promptBuilder.buildSynthesisPrompt(
                verificationFacts,
                riskAgentResult.text(),
                productAgentResult.text(),
                hedgeRatioPct,
                hedgeDecisionReasoning
        );

        LlmGenerationResult llmResult = llmClient.generateReport(prompt, fallbackReport, verificationFacts);
        boolean anyAgentFallback = riskAgentResult.fallback()
                || productAgentResult.fallback()
                || hedgeDecision.fallback()
                || llmResult.fallback();
        List<String> toolCalls = new ArrayList<>();
        toolCalls.addAll(riskAgentResult.toolCalls());
        if (!hedgeDecision.fallback()) {
            toolCalls.add("decide_hedge_strategy");
        }
        toolCalls.addAll(productAgentResult.toolCalls());
        toolCalls.addAll(llmResult.toolCalls());
        List<AgentBreakdownResponse> agentBreakdown = List.of(
                new AgentBreakdownResponse("RiskAnalysisAgent", riskAgentResult.fallback(), riskAgentResult.text()),
                new AgentBreakdownResponse("ProductMatchAgent", productAgentResult.fallback(), productAgentResult.text()),
                new AgentBreakdownResponse("SynthesisAgent", llmResult.fallback(), llmResult.text())
        );

        ConsultHistory history = consultHistoryRepository.save(new ConsultHistory(
                tradeType,
                tradeAmount,
                normalizedCurrency,
                latestRate,
                roundedVolatility,
                riskGrade.getLabel(),
                String.join(", ", strategies),
                String.join(", ", productResponses.stream().map(ProductRecommendationResponse::name).toList()),
                anyAgentFallback,
                String.join(", ", toolCalls),
                llmResult.text()
        ));

        log.info(
                "trade risk consult completed. historyId={}, riskGrade={}, llmFallback={}, toolCalls={}",
                history.getId(),
                riskGrade.getLabel(),
                anyAgentFallback,
                toolCalls
        );

        return new TradeRiskConsultResponse(
                history.getId(),
                tradeType,
                tradeAmount,
                normalizedCurrency,
                latestRate,
                roundedVolatility,
                riskGrade.getLabel(),
                expectedRangeMin,
                expectedRangeMax,
                rates.stream()
                        .skip(Math.max(0, rates.size() - 30))
                        .map(this::round)
                        .toList(),
                estimatedExposureKrw,
                riskMetrics,
                hedgeRatioPct,
                actionItems,
                strategies,
                productResponses,
                anyAgentFallback,
                buildHedgeScenarios(tradeAmount, rangeOffset),
                riskResponsePlan,
                spikeProbabilityPct,
                hedgeDecisionReasoning,
                agentBreakdown,
                toolCalls,
                llmResult.text()
        );
    }

    private int recommendedHedgeRatio(
            VolatilityService.RiskGrade riskGrade,
            long tradeAmount,
            RiskMetricResponse riskMetrics,
            Long lossLimitKrw
    ) {
        if (lossLimitKrw != null && lossLimitKrw > 0 && riskMetrics.varKrw() > 0) {
            double limitUsagePct = riskMetrics.varKrw() * 100.0 / lossLimitKrw;
            if (limitUsagePct >= 100.0) {
                double requiredRatio = 100.0 - (lossLimitKrw * 100.0 / riskMetrics.varKrw());
                return roundUpToStep(Math.min(90.0, requiredRatio), 5);
            }
            if (limitUsagePct >= 70.0) {
                return 30;
            }
            if (limitUsagePct >= 40.0) {
                return 20;
            }
            return 0;
        }
        if (riskGrade == VolatilityService.RiskGrade.HIGH) {
            return 80;
        }
        if (riskGrade == VolatilityService.RiskGrade.MEDIUM && tradeAmount > 100_000_000) {
            return 60;
        }
        if (riskGrade == VolatilityService.RiskGrade.MEDIUM) {
            return 40;
        }
        return 20;
    }

    /**
     * AI가 제안한 헤지비율이 리스크등급별 안전 하한선보다 낮으면 하한선으로 상향 조정한다.
     * fallback(AI 응답 실패)일 때는 이미 결정론적 로직(recommendedHedgeRatio)을 거쳤으므로 건드리지 않는다.
     * 추가 LLM 재요청은 하지 않는다 — Gemini 무료티어 rate limit 여유가 없어서, 재요청 대신
     * 결정론적으로 하한선까지 즉시 올려치는 방식을 택함.
     */
    HedgeGuardrailResult applyHedgeRatioFloor(
            HedgeDecisionResult hedgeDecision,
            VolatilityService.RiskGrade riskGrade
    ) {
        if (hedgeDecision.fallback()) {
            return new HedgeGuardrailResult(hedgeDecision.hedgeRatioPct(), hedgeDecision.reasoning());
        }

        int floor = riskGradeHedgeFloor(riskGrade);
        if (hedgeDecision.hedgeRatioPct() >= floor) {
            return new HedgeGuardrailResult(hedgeDecision.hedgeRatioPct(), hedgeDecision.reasoning());
        }

        log.warn(
                "AI hedge ratio below safety floor. riskGrade={}, aiRatioPct={}, floorPct={}",
                riskGrade, hedgeDecision.hedgeRatioPct(), floor
        );
        String adjustedReasoning = hedgeDecision.reasoning()
                + String.format(
                        " [가드레일] AI 제안 헤지비율 %d%%가 %s 등급 안전 하한선 %d%% 미만이라 %d%%로 상향 조정되었습니다.",
                        hedgeDecision.hedgeRatioPct(), riskGrade.getLabel(), floor, floor
                );
        return new HedgeGuardrailResult(floor, adjustedReasoning);
    }

    private int riskGradeHedgeFloor(VolatilityService.RiskGrade riskGrade) {
        return switch (riskGrade) {
            case HIGH -> HIGH_RISK_HEDGE_FLOOR_PCT;
            case MEDIUM -> MEDIUM_RISK_HEDGE_FLOOR_PCT;
            case LOW -> 0;
        };
    }

    record HedgeGuardrailResult(int hedgeRatioPct, String reasoning) {
    }

    /**
     * 최근 환율 흐름을 자연어 서사로 요약한다. 에이전트 프롬프트에 "재료"로 주입해
     * 스냅샷 숫자만으로는 알 수 없는 추세/모멘텀/변동성 국면 정보를 판단에 반영시키기 위함.
     * 외부 의존성 없이 이미 갖고 있는 rates 리스트에서만 계산한다(신규 API 호출 없음).
     *
     * package-private: 유닛테스트(LlmReportServiceTrendNarrativeTest)에서 직접 호출하기 위함.
     */
    String buildTrendNarrative(List<Double> rates) {
        if (rates == null || rates.size() < 6) {
            return "환율 데이터가 충분하지 않아 추세를 판단할 수 없습니다.";
        }

        int n = rates.size();
        int windowStart = Math.max(0, n - 30);
        List<Double> window = rates.subList(windowStart, n);
        double high = Collections.max(window);
        double current = rates.get(n - 1);
        double vsHighPct = (current - high) / high * 100.0;

        List<String> parts = new ArrayList<>();
        parts.add(String.format(
                "%d일 고점 %.2f 대비 %s%.1f%% 위치",
                window.size(), high, vsHighPct >= 0 ? "+" : "", vsHighPct
        ));

        int streak = 0;
        String direction = null;
        for (int i = n - 1; i > 0; i--) {
            double diff = rates.get(i) - rates.get(i - 1);
            String dayDirection = diff > 0 ? "up" : diff < 0 ? "down" : "flat";
            if (direction == null) {
                direction = dayDirection;
            }
            if (!dayDirection.equals(direction) || "flat".equals(dayDirection)) {
                break;
            }
            streak++;
        }
        if (streak >= 2 && direction != null) {
            parts.add(String.format(
                    "최근 %d일 연속 %s",
                    streak, "up".equals(direction) ? "상승" : "하락"
            ));
        }

        int recentStart = Math.max(0, n - 5);
        int priorStart = Math.max(0, n - 10);
        double recentAvg = average(rates.subList(recentStart, n));
        double priorAvg = priorStart < recentStart
                ? average(rates.subList(priorStart, recentStart))
                : recentAvg;
        double momentumPct = priorAvg == 0 ? 0.0 : (recentAvg - priorAvg) / priorAvg * 100.0;
        if (Math.abs(momentumPct) >= 0.1) {
            parts.add(String.format(
                    "직전 5일 평균이 이전 5일 대비 %.1f%% %s",
                    Math.abs(momentumPct), momentumPct > 0 ? "상승" : "하락"
            ));
        }

        parts.add("변동성은 최근 10일 기준 " + volatilityRegime(rates) + " 국면");

        return String.join(". ", parts) + ".";
    }

    private String volatilityRegime(List<Double> rates) {
        List<Double> dailyReturns = new ArrayList<>(rates.size() - 1);
        for (int i = 1; i < rates.size(); i++) {
            double previous = rates.get(i - 1);
            if (previous != 0) {
                dailyReturns.add((rates.get(i) - previous) / previous);
            }
        }
        if (dailyReturns.size() < 2) {
            return "보통";
        }
        int recentCount = Math.min(10, dailyReturns.size());
        List<Double> recentReturns = dailyReturns.subList(dailyReturns.size() - recentCount, dailyReturns.size());
        if (recentReturns.size() < 2) {
            return "보통";
        }

        double recentStd = standardDeviation(recentReturns);
        double fullStd = standardDeviation(dailyReturns);
        if (fullStd == 0) {
            return "보통";
        }
        double ratio = recentStd / fullStd;
        if (ratio > 1.2) {
            return "확대";
        }
        if (ratio < 0.8) {
            return "축소";
        }
        return "보통";
    }

    private double average(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private double standardDeviation(List<Double> values) {
        double mean = average(values);
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0.0);
        return Math.sqrt(variance);
    }

    private String fallbackRiskAgentSummary(
            VolatilityService.RiskGrade riskGrade,
            RiskMetricResponse riskMetrics,
            double spikeProbabilityPct
    ) {
        return "Risk grade " + riskGrade.getLabel()
                + ", 95% VaR " + String.format("%,d", riskMetrics.varKrw())
                + " KRW, CVaR " + String.format("%,d", riskMetrics.cvarKrw())
                + " KRW, spike probability " + spikeProbabilityPct + "%.";
    }

    private String fallbackHedgeReasoning(
            VolatilityService.RiskGrade riskGrade,
            RiskMetricResponse riskMetrics,
            Long lossLimitKrw,
            int hedgeRatioPct
    ) {
        String limitText = lossLimitKrw == null
                ? "no user loss limit"
                : "loss limit " + String.format("%,d", lossLimitKrw) + " KRW";
        return "Fallback hedge ratio " + hedgeRatioPct + "% was selected from risk grade "
                + riskGrade.getLabel() + ", VaR " + String.format("%,d", riskMetrics.varKrw())
                + " KRW, and " + limitText + ".";
    }

    private String fallbackProductAgentSummary(
            List<ProductRecommendationResponse> productResponses,
            int hedgeRatioPct
    ) {
        return "Candidate products: " + productResponses.stream()
                .map(product -> product.name() + "(" + product.applicationLikelihood() + ", score=" + product.readinessScore() + ")")
                .toList()
                + ". Decided hedge ratio: " + hedgeRatioPct + "%.";
    }

    private int roundUpToStep(double value, int step) {
        return (int) (Math.ceil(value / step) * step);
    }

    private List<String> buildActionItems(String tradeType, VolatilityService.RiskGrade riskGrade, int hedgeRatioPct) {
        if (riskGrade == VolatilityService.RiskGrade.HIGH) {
            return List.of(
                    "선물환 견적을 확인하고 " + hedgeRatioPct + "% 수준의 헤지안을 비교하세요.",
                    "환변동보험 가입 가능 여부를 확인하세요.",
                    requiredContractDocument(tradeType) + " 보유 여부를 확인하세요.",
                    "목표환율과 손실한도를 등록해 일일 모니터링을 유지하세요."
            );
        }
        if (riskGrade == VolatilityService.RiskGrade.MEDIUM) {
            return List.of(
                    "결제 예정일 기준 선물환 만기일을 확인하세요.",
                    "목표환율 아래로 내려갈 때 받을 알림 기준을 설정하세요.",
                    requiredContractDocument(tradeType) + "와 인보이스를 준비하세요."
            );
        }
        return List.of(
                "현재 환율과 목표환율 차이를 확인하세요.",
                "거래를 등록해 매일 예상 손익 변화를 추적하세요.",
                requiredContractDocument(tradeType) + " 준비 여부를 확인하세요."
        );
    }

    private List<RiskResponsePlanStepResponse> buildRiskResponsePlan(
            String tradeType,
            VolatilityService.RiskGrade riskGrade,
            int hedgeRatioPct,
            int daysUntilSettlement,
            RiskMetricResponse riskMetrics
    ) {
        List<RiskResponsePlanStepResponse> steps = new ArrayList<>();
        String contractDocument = "export".equals(tradeType) ? "수출계약서 또는 수출신용장" : "수입계약서와 결제조건";
        String riskBasis = "95% VaR " + String.format("%,d", riskMetrics.varKrw()) + "원 / CVaR "
                + String.format("%,d", riskMetrics.cvarKrw()) + "원 기준";

        if (daysUntilSettlement > 30) {
            steps.add(new RiskResponsePlanStepResponse(
                    "D-30",
                    riskGrade == VolatilityService.RiskGrade.HIGH ? "high" : "medium",
                    "목표환율과 손실한도를 확정하고 " + hedgeRatioPct + "% 헤지 기준을 내부 결재선에 공유하세요.",
                    riskBasis + "으로 결제일까지의 잠재 손실 한도를 먼저 고정해야 합니다."
            ));
        }

        if (daysUntilSettlement > 14) {
            steps.add(new RiskResponsePlanStepResponse(
                    "D-14",
                    riskGrade == VolatilityService.RiskGrade.LOW ? "medium" : "high",
                    "선물환 견적과 환변동보험 가능 여부를 비교하고 실행 상품을 1개로 좁히세요.",
                    "결제일이 가까워질수록 환율 급변에 대응할 시간이 줄어듭니다."
            ));
        }

        if (daysUntilSettlement > 7) {
            steps.add(new RiskResponsePlanStepResponse(
                    "D-7",
                    "high",
                    contractDocument + " 준비 상태를 확인하고 부족 서류를 마감하세요.",
                    "상품 신청 가능성은 리스크 수준보다 서류 준비 상태에 크게 좌우됩니다."
            ));
        }

        steps.add(new RiskResponsePlanStepResponse(
                "D-Day",
                "high",
                "실제 고시환율과 목표환율 차이를 확인하고 환전/결제 실행 여부를 기록하세요.",
                "최종 실행 환율을 남겨야 이후 손익 히스토리와 헤지 효과를 비교할 수 있습니다."
        ));

        return steps;
    }

    private String buildVerificationFacts(
            String tradeType,
            long tradeAmount,
            String currency,
            List<Double> rates,
            double roundedVolatility,
            VolatilityService.RiskGrade riskGrade,
            double expectedRangeMin,
            double expectedRangeMax,
            long estimatedExposureKrw,
            RiskMetricResponse riskMetrics,
            int hedgeRatioPct,
            List<String> actionItems,
            List<String> strategies,
            List<ProductRecommendationResponse> productResponses,
            List<RiskResponsePlanStepResponse> riskResponsePlan,
            double spikeProbabilityPct,
            String hedgeDecisionReasoning
    ) {
        return """
                - 거래 유형: %s
                - 거래 금액: %,d %s
                - 최신 %s/KRW 환율: %.2f
                - 환율 데이터 개수: %d
                - 연환산 변동성: %.2f%%
                - 위험 등급: %s
                - 1개월 예상 환율 범위: %.2f원~%.2f원
                - 예상 환리스크 노출액: %,d원
                - Historical VaR 신뢰수준: %d%%
                - VaR 분석 기간: %d일, 추정 거래일: %d일
                - 1일 VaR/CVaR: %.2f%% / %.2f%%
                - 결제기간 VaR/CVaR: %.2f%% / %.2f%%
                - VaR 금액: %,d원
                - CVaR 금액: %,d원
                - 권장 헤지 비율: %d%%
                - 오늘 할 일: %s
                - 추천 전략: %s
                - 추천 상품: %s
                - 리스크 대응 플랜: %s
                """.formatted(
                tradeTypeLabel(tradeType),
                tradeAmount,
                currency,
                currency,
                rates.get(rates.size() - 1),
                rates.size(),
                roundedVolatility,
                riskGrade.getLabel(),
                expectedRangeMin,
                expectedRangeMax,
                estimatedExposureKrw,
                riskMetrics.confidenceLevelPct(),
                riskMetrics.horizonDays(),
                riskMetrics.horizonTradingDays(),
                riskMetrics.dailyVarPct(),
                riskMetrics.dailyCvarPct(),
                riskMetrics.horizonVarPct(),
                riskMetrics.horizonCvarPct(),
                riskMetrics.varKrw(),
                riskMetrics.cvarKrw(),
                hedgeRatioPct,
                actionItems,
                strategies,
                productResponses.stream().map(ProductRecommendationResponse::name).toList(),
                riskResponsePlan.stream()
                        .map(step -> step.phase() + " " + step.action())
                        .toList()
        );
    }

    private String requiredContractDocument(String tradeType) {
        return "export".equals(tradeType) ? "수출계약서 또는 수출신용장" : "수입계약서";
    }

    private String buildFallbackReport(
            String tradeType,
            long tradeAmount,
            String currency,
            List<Double> rates,
            double volatility,
            VolatilityService.RiskGrade riskGrade,
            List<String> strategies,
            List<TradeFinanceProduct> products,
            double expectedRangeMin,
            double expectedRangeMax,
            long estimatedExposureKrw,
            RiskMetricResponse riskMetrics,
            int hedgeRatioPct,
            List<String> actionItems
    ) {
        return """
                1. 핵심 요약
                %s 거래 %,d%s 기준 최신 %s/KRW 환율은 %.2f원이며, 현재 위험 등급은 %s입니다.

                2. 환율 리스크 판단
                최근 %d개 환율 데이터 기준 연환산 변동성은 %.2f%%입니다.
                1개월 예상 환율 범위는 %.2f원~%.2f원이고, 예상 환리스크 노출액은 약 %,d원입니다.
                95%% Historical VaR는 %,d원, CVaR는 %,d원으로 계산되어 극단 구간 손실까지 함께 참고해야 합니다.

                3. 실행 제안
                권장 헤지 비율은 약 %d%%입니다.
                추천 전략:
                %s

                4. 오늘 할 일
                %s

                5. 추천 상품
                %s

                6. 유의사항
                본 결과는 현재 수집된 환율 데이터와 기본 매칭 규칙에 따른 참고용 결과입니다. 실제 신청 전에는 계약 조건과 은행 심사를 확인해야 합니다.
                """.formatted(
                tradeTypeLabel(tradeType),
                tradeAmount,
                currencyUnitLabel(currency),
                currency,
                rates.get(rates.size() - 1),
                riskGrade.getLabel(),
                rates.size(),
                volatility,
                expectedRangeMin,
                expectedRangeMax,
                estimatedExposureKrw,
                riskMetrics.varKrw(),
                riskMetrics.cvarKrw(),
                hedgeRatioPct,
                formatBulletList(strategies),
                formatNumberedList(actionItems),
                formatBulletList(products.stream().map(TradeFinanceProduct::getName).toList())
        );
    }

    private String tradeTypeLabel(String tradeType) {
        return "export".equals(tradeType) ? "수출" : "수입";
    }

    private String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return "USD";
        }
        return switch (currency.toUpperCase()) {
            case "CNY" -> "CNY";
            case "JPY" -> "JPY";
            default -> "USD";
        };
    }

    private String currencyUnitLabel(String currency) {
        return switch (currency) {
            case "CNY" -> "위안";
            case "JPY" -> "엔";
            default -> "달러";
        };
    }

    private String formatBulletList(List<String> values) {
        return values.stream()
                .map(value -> "- " + value)
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    private String formatNumberedList(List<String> values) {
        return java.util.stream.IntStream.range(0, values.size())
                .mapToObj(index -> (index + 1) + ". " + values.get(index))
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private List<HedgeScenarioResponse> buildHedgeScenarios(long tradeAmount, double rangeOffset) {
        List<HedgeScenarioResponse> scenarios = new ArrayList<>();
        int[] ratios = {0, 30, 50};

        for (int ratio : ratios) {
            double exposureFactor = 1 - (ratio / 100.0);
            long worst = Math.round(-tradeAmount * rangeOffset * exposureFactor);
            long best = Math.round(tradeAmount * rangeOffset * exposureFactor);
            String label = ratio == 0 ? "무헤지" : ratio + "% 선물환";
            String note = ratio == 0
                    ? "헤지 없이 환율 변동에 전액 노출됩니다."
                    : "거래금액의 " + ratio + "%를 선물환으로 고정해 노출을 줄입니다.";
            scenarios.add(new HedgeScenarioResponse(label, ratio, worst, best, note));
        }

        scenarios.add(new HedgeScenarioResponse(
                "환변동보험",
                null,
                null,
                null,
                "보험 가입 시 손실이 일정 수준 이하로 제한됩니다. 실제 보험료와 보장한도는 상품 약관에 따라 다르니 별도 확인이 필요합니다."
        ));

        return scenarios;
    }
}