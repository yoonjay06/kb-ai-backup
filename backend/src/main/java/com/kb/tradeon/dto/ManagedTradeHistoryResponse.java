package com.kb.tradeon.dto;

import com.kb.tradeon.domain.ManagedTradeHistory;

import java.time.LocalDate;

public record ManagedTradeHistoryResponse(
        LocalDate snapshotDate,
        double currentRate,
        long expectedKrwAmount,
        long changeFromPreviousKrw,
        long estimatedLossKrw,
        String status
) {
    public static ManagedTradeHistoryResponse from(ManagedTradeHistory history) {
        return new ManagedTradeHistoryResponse(
                history.getSnapshotDate(),
                history.getCurrentRate(),
                history.getExpectedKrwAmount(),
                history.getChangeFromPreviousKrw(),
                history.getEstimatedLossKrw(),
                history.getStatus()
        );
    }
}
