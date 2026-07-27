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

    @Column(name = "has_contract", nullable = false, columnDefinition = "boolean default true")
    private boolean hasContract = true;

    @Column(name = "has_letter_of_credit", nullable = false, columnDefinition = "boolean default false")
    private boolean hasLetterOfCredit = false;

    @Column(name = "settlement_date_confirmed", nullable = false, columnDefinition = "boolean default true")
    private boolean settlementDateConfirmed = true;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean sme = true;

    @Column(name = "payment_method_confirmed", nullable = false, columnDefinition = "boolean default true")
    private boolean paymentMethodConfirmed = true;

    @Column(name = "repeat_trade", nullable = false, columnDefinition = "boolean default false")
    private boolean repeatTrade = false;

    @Column(name = "buyer_credit_stable", nullable = false, columnDefinition = "boolean default true")
    private boolean buyerCreditStable = true;

    @Column(name = "collateral_available", nullable = false, columnDefinition = "boolean default false")
    private boolean collateralAvailable = false;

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
        this.hasContract = true;
        this.hasLetterOfCredit = false;
        this.settlementDateConfirmed = true;
        this.sme = true;
        this.paymentMethodConfirmed = true;
        this.repeatTrade = false;
        this.buyerCreditStable = true;
        this.collateralAvailable = false;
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
            Boolean alertEnabled,
            Boolean hasContract,
            Boolean hasLetterOfCredit,
            Boolean settlementDateConfirmed,
            Boolean sme,
            Boolean paymentMethodConfirmed,
            Boolean repeatTrade,
            Boolean buyerCreditStable,
            Boolean collateralAvailable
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
        this.hasContract = hasContract == null || hasContract;
        this.hasLetterOfCredit = hasLetterOfCredit != null && hasLetterOfCredit;
        this.settlementDateConfirmed = settlementDateConfirmed == null || settlementDateConfirmed;
        this.sme = sme == null || sme;
        this.paymentMethodConfirmed = paymentMethodConfirmed == null || paymentMethodConfirmed;
        this.repeatTrade = repeatTrade != null && repeatTrade;
        this.buyerCreditStable = buyerCreditStable == null || buyerCreditStable;
        this.collateralAvailable = collateralAvailable != null && collateralAvailable;
    }
}
