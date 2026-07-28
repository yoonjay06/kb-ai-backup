package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "무역 환리스크 상담 요청")
public record TradeRiskConsultRequest(
        @Schema(description = "거래 유형. export 또는 import", example = "export", allowableValues = {"export", "import"})
        @NotBlank(message = "tradeType은 필수입니다.")
        @Pattern(regexp = "export|import", message = "tradeType은 export 또는 import만 허용합니다.")
        String tradeType,

        @Schema(description = "거래 금액", example = "100000")
        @NotNull(message = "tradeAmount는 필수입니다.")
        @Positive(message = "tradeAmount는 0보다 커야 합니다.")
        Long tradeAmount,

        @Schema(description = "결제 통화", example = "USD", allowableValues = {"USD", "CNY", "JPY"})
        @Pattern(regexp = "USD|CNY|JPY", message = "currency는 USD, CNY, JPY만 허용합니다.")
        String currency,

        @Schema(description = "결제 예정일", example = "2026-09-30")
        LocalDate settlementDate,

        @Schema(description = "Loss limit in KRW", example = "3000000")
        @Positive(message = "lossLimitKrw must be greater than 0.")
        Long lossLimitKrw,

        @Schema(description = "계약서 보유 여부", example = "true")
        Boolean hasContract,

        @Schema(description = "신용장 보유 여부", example = "false")
        Boolean hasLetterOfCredit,

        @Schema(description = "결제 예정일 확정 여부", example = "true")
        Boolean settlementDateConfirmed,

        @Schema(description = "중소기업 여부", example = "true")
        Boolean sme,

        @Schema(description = "결제 방식 확정 여부", example = "true")
        Boolean paymentMethodConfirmed,

        @Schema(description = "반복 거래 여부", example = "true")
        Boolean repeatTrade,

        @Schema(description = "거래 상대방 신용 상태 양호 여부", example = "true")
        Boolean buyerCreditStable,

        @Schema(description = "담보 또는 보증 제공 가능 여부", example = "false")
        Boolean collateralAvailable
) {
}
