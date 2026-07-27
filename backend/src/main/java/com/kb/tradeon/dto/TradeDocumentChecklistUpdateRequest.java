package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "거래별 상품 서류 체크 상태 변경 요청")
public record TradeDocumentChecklistUpdateRequest(
        @NotBlank
        String productKey,

        @NotBlank
        String productName,

        @NotBlank
        String documentName,

        @NotNull
        Boolean checked
) {
}
