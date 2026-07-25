package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "헤지 비율별 손익 시나리오")
public record HedgeScenarioResponse(
        @Schema(description = "시나리오 라벨", example = "30% 선물환")
        String label,

        @Schema(description = "헤지 비율(%). 보험 옵션은 null", example = "30")
        Integer hedgeRatioPct,

        @Schema(description = "최악 시나리오 손익(KRW). 보험 옵션은 null", example = "-2600000")
        Long worstCaseKrw,

        @Schema(description = "최선 시나리오 손익(KRW). 보험 옵션은 null", example = "3100000")
        Long bestCaseKrw,

        @Schema(description = "참고 설명")
        String note
) {
}