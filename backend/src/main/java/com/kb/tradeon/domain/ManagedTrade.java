package com.kb.tradeon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "managed_trades")
@Getter
@NoArgsConstructor
public class ManagedTrade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(name = "trade_type", nullable = false)
    private String tradeType;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private String currency;

    @Column(name = "trade_amount", nullable = false)
    private Long tradeAmount;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;

    @Column(name = "target_rate")
    private Double targetRate;

    @Column(name = "warning_rate")
    private Double warningRate;

    @Column(name = "loss_limit_krw")
    private Long lossLimitKrw;

    @Column(name = "alert_enabled", nullable = false, columnDefinition = "boolean default true")
    private boolean alertEnabled = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ManagedTrade(
            AppUser user,
            String tradeType,
            String country,
            String currency,
            Long tradeAmount,
            LocalDate settlementDate,
            Double targetRate,
            Double warningRate,
            Long lossLimitKrw
    ) {
        this.user = user;
        this.tradeType = tradeType;
        this.country = country;
        this.currency = currency;
        this.tradeAmount = tradeAmount;
        this.settlementDate = settlementDate;
        this.targetRate = targetRate;
        this.warningRate = warningRate;
        this.lossLimitKrw = lossLimitKrw;
        this.alertEnabled = true;
        this.createdAt = LocalDateTime.now();
    }

    public void update(
            String tradeType,
            String country,
            String currency,
            Long tradeAmount,
            LocalDate settlementDate,
            Double targetRate,
            Double warningRate,
            Long lossLimitKrw,
            Boolean alertEnabled
    ) {
        this.tradeType = tradeType;
        this.country = country;
        this.currency = currency;
        this.tradeAmount = tradeAmount;
        this.settlementDate = settlementDate;
        this.targetRate = targetRate;
        this.warningRate = warningRate;
        this.lossLimitKrw = lossLimitKrw;
        this.alertEnabled = alertEnabled == null || alertEnabled;
    }
}
