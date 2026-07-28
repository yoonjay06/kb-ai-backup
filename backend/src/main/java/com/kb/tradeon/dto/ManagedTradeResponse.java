package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Schema(description = "관리 중인 무역 거래")
public record ManagedTradeResponse(
        Long id,
        String tradeType,
        String country,
        String currency,
        Long tradeAmount,
        LocalDate settlementDate,
        Double targetRate,
        Double warningRate,
        Long lossLimitKrw,
        boolean alertEnabled,
        boolean hasContract,
        boolean hasLetterOfCredit,
        boolean settlementDateConfirmed,
        boolean sme,
        boolean paymentMethodConfirmed,
        boolean repeatTrade,
        boolean buyerCreditStable,
        boolean collateralAvailable,
        LocalDateTime createdAt
) {
}
