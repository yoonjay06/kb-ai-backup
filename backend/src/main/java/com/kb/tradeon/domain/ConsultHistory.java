package com.kb.tradeon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "consult_histories")
@Getter
@NoArgsConstructor
public class ConsultHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trade_type", nullable = false)
    private String tradeType;

    @Column(name = "trade_amount", nullable = false)
    private Long tradeAmount;

    @Column
    private String currency;

    @Column(name = "latest_rate", nullable = false)
    private Double latestRate;

    @Column(name = "annualized_volatility_pct", nullable = false)
    private Double annualizedVolatilityPct;

    @Column(name = "risk_grade", nullable = false)
    private String riskGrade;

    @Lob
    @Column(name = "recommended_strategies", nullable = false)
    private String recommendedStrategies;

    @Lob
    @Column(name = "recommended_products", nullable = false)
    private String recommendedProducts;

    @Column(name = "llm_fallback", nullable = false)
    private Boolean llmFallback;

    @Lob
    @Column(name = "llm_tool_calls", nullable = false)
    private String llmToolCalls;

    @Lob
    @Column(nullable = false)
    private String report;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ConsultHistory(
            String tradeType,
            Long tradeAmount,
            String currency,
            Double latestRate,
            Double annualizedVolatilityPct,
            String riskGrade,
            String recommendedStrategies,
            String recommendedProducts,
            Boolean llmFallback,
            String llmToolCalls,
            String report
    ) {
        this.tradeType = tradeType;
        this.tradeAmount = tradeAmount;
        this.currency = currency;
        this.latestRate = latestRate;
        this.annualizedVolatilityPct = annualizedVolatilityPct;
        this.riskGrade = riskGrade;
        this.recommendedStrategies = recommendedStrategies;
        this.recommendedProducts = recommendedProducts;
        this.llmFallback = llmFallback;
        this.llmToolCalls = llmToolCalls;
        this.report = report;
        this.createdAt = LocalDateTime.now();
    }
}
