package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeAlert;

import java.time.LocalDateTime;

public record TradeAlertResponse(
        Long id,
        Long tradeId,
        String alertType,
        String message,
        boolean read,
        LocalDateTime createdAt
) {
    public static TradeAlertResponse from(TradeAlert alert) {
        return new TradeAlertResponse(
                alert.getId(),
                alert.getTrade().getId(),
                alert.getAlertType(),
                alert.getMessage(),
                alert.getReadAt() != null,
                alert.getCreatedAt()
        );
    }
}
