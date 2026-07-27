package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "관리할 무역 거래 등록 요청")
public record ManagedTradeRequest(
        @Schema(description = "거래 유형", example = "export", allowableValues = {"export", "import"})
        @NotBlank(message = "tradeType은 필수입니다.")
        @Pattern(regexp = "export|import", message = "tradeType은 export 또는 import만 허용됩니다.")
        String tradeType,

        @Schema(description = "거래 국가 코드", example = "US")
        @NotBlank(message = "country는 필수입니다.")
        String country,

        @Schema(description = "결제 통화", example = "USD")
        @NotBlank(message = "currency는 필수입니다.")
        String currency,

        @Schema(description = "거래 금액", example = "100000")
        @NotNull(message = "tradeAmount는 필수입니다.")
        @Positive(message = "tradeAmount는 0보다 커야 합니다.")
        Long tradeAmount,

        @Schema(description = "결제 예정일", example = "2026-09-30")
        @NotNull(message = "settlementDate는 필수입니다.")
        @FutureOrPresent(message = "settlementDate는 오늘 이후여야 합니다.")
        LocalDate settlementDate,

        @Schema(description = "목표 환율", example = "1480.0")
        @Positive(message = "targetRate는 0보다 커야 합니다.")
        Double targetRate,

        @Schema(description = "주의 환율", example = "1450.0")
        @Positive(message = "warningRate는 0보다 커야 합니다.")
        Double warningRate,

        @Schema(description = "손실 한도 원화", example = "3000000")
        @Positive(message = "lossLimitKrw는 0보다 커야 합니다.")
        Long lossLimitKrw,

        @Schema(description = "인앱 알림 사용 여부", example = "true")
        Boolean alertEnabled,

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

        @Schema(description = "반복 거래 여부", example = "false")
        Boolean repeatTrade,

        @Schema(description = "거래 상대방 신용 상태 양호 여부", example = "true")
        Boolean buyerCreditStable,

        @Schema(description = "담보 또는 보증 제공 가능 여부", example = "false")
        Boolean collateralAvailable
) {
}
