package com.kb.tradeon.controller;

import com.kb.tradeon.client.EcosClient;
import com.kb.tradeon.domain.TradeFinanceProduct;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.service.LlmReportService;
import com.kb.tradeon.service.StrategyMatcher;
import com.kb.tradeon.service.VolatilityService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class HealthController {

    private final EcosClient ecosClient;

    public HealthController(EcosClient ecosClient) {
        this.ecosClient = ecosClient;
    }

    @GetMapping("/api/health")
    public String health() {
        return "OK";
    }

    @GetMapping("/api/test-ecos")
    public List<Double> testEcos() {
        return ecosClient.fetchRecentDailyRates(14);
    }

    @Autowired
    private VolatilityService volatilityService;

    @GetMapping("/api/test-volatility")
    public Map<String, Object> testVolatility() {
        List<Double> rates = ecosClient.fetchRecentDailyRates(60);
        double volatility = volatilityService.calculateAnnualizedVolatility(rates);
        VolatilityService.RiskGrade grade = volatilityService.determineRiskGrade(volatility);

        return Map.of(
            "dataPoints", rates.size(),
            "annualizedVolatilityPct", Math.round(volatility * 100) / 100.0,
            "riskGrade", grade.getLabel()
        );
    }

    @Autowired
    private StrategyMatcher strategyMatcher;

    @GetMapping("/api/test-products")
    public List<TradeFinanceProduct> testProducts(@RequestParam String tradeType) {
        return strategyMatcher.matchProducts(tradeType);
    }

    @Autowired
    private LlmReportService llmReportService;

    @GetMapping("/api/test-llm-report")
    public TradeRiskConsultResponse testLlmReport(
            @RequestParam(defaultValue = "export") String tradeType,
            @RequestParam(defaultValue = "100000") long tradeAmount
    ) {
        return llmReportService.generateReport(tradeType, tradeAmount);
    }

    
}
