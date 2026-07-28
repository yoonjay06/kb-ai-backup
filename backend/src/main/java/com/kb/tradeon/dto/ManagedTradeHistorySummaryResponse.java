package com.kb.tradeon.dto;

public record ManagedTradeHistorySummaryResponse(
        Long currentExpectedKrwAmount,
        Long previousExpectedKrwAmount,
        Long weekAgoExpectedKrwAmount,
        Long monthAgoExpectedKrwAmount,
        Long changeFromPreviousKrw,
        Long changeFromWeekAgoKrw,
        Long changeFromMonthAgoKrw
) {
}
