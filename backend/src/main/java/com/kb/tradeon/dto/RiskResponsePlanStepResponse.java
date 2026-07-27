package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "결제일까지의 리스크 대응 플랜 단계")
public record RiskResponsePlanStepResponse(
        @Schema(description = "실행 시점", example = "D-30")
        String phase,

        @Schema(description = "우선순위", example = "high")
        String priority,

        @Schema(description = "권장 실행 항목", example = "선물환 견적을 비교하고 목표 헤지 비율을 확정하세요.")
        String action,

        @Schema(description = "실행 근거", example = "95% VaR 기준 예상 손실이 커지고 있습니다.")
        String reason
) {
}
