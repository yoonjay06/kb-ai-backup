package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeTodayActionItem;

import java.time.LocalDate;

public record TradeTodayActionResponse(
        Long id,
        Long tradeId,
        LocalDate actionDate,
        String actionText,
        boolean checked
) {
    public static TradeTodayActionResponse from(TradeTodayActionItem item) {
        return new TradeTodayActionResponse(
                item.getId(),
                item.getTrade().getId(),
                item.getActionDate(),
                item.getActionText(),
                item.isChecked()
        );
    }
}
