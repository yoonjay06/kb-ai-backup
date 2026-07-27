package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "등록 거래 전체 기준 포트폴리오 환리스크 요약")
public record PortfolioRiskResponse(
        @Schema(description = "집계 대상 거래 수", example = "3")
        int tradeCount,

        @Schema(description = "수출입 방향을 상쇄하기 전 총 노출액(KRW)", example = "290000000")
        long totalGrossExposureKrw,

        @Schema(description = "수출입 방향을 상쇄한 뒤 순노출액(KRW)", example = "170000000")
        long totalNetExposureKrw,

        @Schema(description = "자연 헤지로 상쇄된 금액(KRW)", example = "120000000")
        long naturalHedgeReductionKrw,

        @Schema(description = "자연 헤지 상쇄율(%)", example = "41.38")
        double naturalHedgeReductionPct,

        @Schema(description = "포트폴리오 판단 요약")
        String summary,

        @Schema(description = "통화별 노출 상세")
        List<PortfolioCurrencyExposureResponse> currencyExposures
) {
}
