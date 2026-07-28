package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "Managed trade create/update request")
public record ManagedTradeRequest(
        @Schema(description = "Trade type", example = "export", allowableValues = {"export", "import"})
        @NotBlank(message = "tradeType is required.")
        @Pattern(regexp = "export|import", message = "tradeType must be export or import.")
        String tradeType,

        @Schema(description = "Trade country code", example = "US")
        @NotBlank(message = "country is required.")
        String country,

        @Schema(description = "Settlement currency", example = "USD", allowableValues = {"USD", "CNY", "JPY"})
        @NotBlank(message = "currency is required.")
        @Pattern(regexp = "USD|CNY|JPY", message = "currency must be USD, CNY, or JPY.")
        String currency,

        @Schema(description = "Trade amount in settlement currency", example = "100000")
        @NotNull(message = "tradeAmount is required.")
        @Positive(message = "tradeAmount must be greater than 0.")
        Long tradeAmount,

        @Schema(description = "Settlement date", example = "2026-09-30")
        @NotNull(message = "settlementDate is required.")
        @FutureOrPresent(message = "settlementDate must be today or later.")
        LocalDate settlementDate,

        @Schema(description = "Target exchange rate", example = "1480.0")
        @Positive(message = "targetRate must be greater than 0.")
        Double targetRate,

        @Schema(description = "Warning exchange rate", example = "1450.0")
        @Positive(message = "warningRate must be greater than 0.")
        Double warningRate,

        @Schema(description = "Loss limit in KRW", example = "3000000")
        @Positive(message = "lossLimitKrw must be greater than 0.")
        Long lossLimitKrw,

        @Schema(description = "Whether in-app alerts are enabled", example = "true")
        Boolean alertEnabled,

        @Schema(description = "Whether the user has a contract", example = "true")
        Boolean hasContract,

        @Schema(description = "Whether the user has a letter of credit", example = "false")
        Boolean hasLetterOfCredit,

        @Schema(description = "Whether the settlement date is confirmed", example = "true")
        Boolean settlementDateConfirmed,

        @Schema(description = "Whether the user is an SME", example = "true")
        Boolean sme,

        @Schema(description = "Whether payment method is confirmed", example = "true")
        Boolean paymentMethodConfirmed,

        @Schema(description = "Whether this is a repeated trade", example = "false")
        Boolean repeatTrade,

        @Schema(description = "Whether buyer credit is stable", example = "true")
        Boolean buyerCreditStable,

        @Schema(description = "Whether collateral or guarantee is available", example = "false")
        Boolean collateralAvailable
) {
}
