package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Historical VaR/CVaR 기반 환리스크 정량 지표")
public record RiskMetricResponse(
        @Schema(description = "VaR 신뢰수준(%)", example = "95")
        int confidenceLevelPct,

        @Schema(description = "결제일까지 남은 달력일", example = "64")
        int horizonDays,

        @Schema(description = "결제일까지 남은 추정 거래일", example = "46")
        int horizonTradingDays,

        @Schema(description = "1일 Historical VaR 비율(%)", example = "0.42")
        double dailyVarPct,

        @Schema(description = "1일 Historical CVaR 비율(%)", example = "0.61")
        double dailyCvarPct,

        @Schema(description = "결제기간 반영 VaR 비율(%)", example = "2.85")
        double horizonVarPct,

        @Schema(description = "결제기간 반영 CVaR 비율(%)", example = "4.14")
        double horizonCvarPct,

        @Schema(description = "결제기간 반영 VaR 금액(KRW)", example = "4218000")
        long varKrw,

        @Schema(description = "결제기간 반영 CVaR 금액(KRW)", example = "6127000")
        long cvarKrw
) {
}
