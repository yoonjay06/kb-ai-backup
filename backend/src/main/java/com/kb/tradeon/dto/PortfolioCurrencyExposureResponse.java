package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "통화별 포트폴리오 노출 상세")
public record PortfolioCurrencyExposureResponse(
        @Schema(description = "통화 코드", example = "USD")
        String currency,

        @Schema(description = "수출 예정 금액", example = "100000")
        long exportAmount,

        @Schema(description = "수입 예정 금액", example = "40000")
        long importAmount,

        @Schema(description = "수출입 상쇄 후 순노출 외화 금액", example = "60000")
        long netAmount,

        @Schema(description = "순노출 방향", example = "export")
        String netDirection,

        @Schema(description = "현재 환율", example = "1500.0")
        double currentRate,

        @Schema(description = "총 노출액(KRW)", example = "210000000")
        long grossExposureKrw,

        @Schema(description = "순노출액(KRW)", example = "90000000")
        long netExposureKrw,

        @Schema(description = "자연 헤지 상쇄 금액(KRW)", example = "120000000")
        long naturalHedgeReductionKrw,

        @Schema(description = "자연 헤지 상쇄율(%)", example = "57.14")
        double naturalHedgeReductionPct
) {
}
