package com.kb.tradeon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(
        name = "exchange_rate_cache",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_exchange_rate_cache_stat_item_date",
                columnNames = {"stat_code", "item_code", "rate_date"}
        )
)
@Getter
@NoArgsConstructor
public class ExchangeRateCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stat_code", nullable = false)
    private String statCode;

    @Column(name = "item_code", nullable = false)
    private String itemCode;

    @Column(name = "rate_date", nullable = false)
    private LocalDate rateDate;

    @Column(nullable = false)
    private Double rate;

    public ExchangeRateCache(String statCode, String itemCode, LocalDate rateDate, Double rate) {
        this.statCode = statCode;
        this.itemCode = itemCode;
        this.rateDate = rateDate;
        this.rate = rate;
    }
}
