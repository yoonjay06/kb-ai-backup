package com.kb.tradeon.dto;

import jakarta.validation.constraints.NotNull;

public record TradeTodayActionUpdateRequest(
        @NotNull
        Boolean checked
) {
}
