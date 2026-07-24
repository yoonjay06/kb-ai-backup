package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "무역 거래 현재 모니터링 상태")
public record ManagedTradeStatusResponse(
        Long tradeId,
        String tradeType,
        String country,
        String currency,
        Long tradeAmount,
        LocalDate settlementDate,
        double currentRate,
        double previousRate,
        double expectedKrwAmount,
        double previousExpectedKrwAmount,
        Long changeFromPreviousKrw,
        Double targetGapPct,
        String status,
        String statusLabel,
        String message,
        Long estimatedLossKrw,
        List<String> todayActions
) {
}
