package com.kb.tradeon.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "trade_finance_products")
@Getter
@NoArgsConstructor
public class TradeFinanceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    // "export", "import", "both" 중 하나
    @Column(name = "trade_type", nullable = false)
    private String tradeType;

    @Column(name = "eligibility_note", columnDefinition = "TEXT")
    private String eligibilityNote;

    @Column(columnDefinition = "TEXT")
    private String description;

    public TradeFinanceProduct(String name, String tradeType, String eligibilityNote, String description) {
        this.name = name;
        this.tradeType = tradeType;
        this.eligibilityNote = eligibilityNote;
        this.description = description;
    }
}