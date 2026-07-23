package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Schema(description = "무역 환리스크 상담 요청")
public record TradeRiskConsultRequest(
        @Schema(description = "거래 유형. export 또는 import", example = "export", allowableValues = {"export", "import"})
        @NotBlank(message = "tradeType은 필수입니다.")
        @Pattern(regexp = "export|import", message = "tradeType은 export 또는 import만 허용됩니다.")
        String tradeType,

        @Schema(description = "거래 금액", example = "100000")
        @NotNull(message = "tradeAmount는 필수입니다.")
        @Positive(message = "tradeAmount는 0보다 커야 합니다.")
        Long tradeAmount
) {
}
