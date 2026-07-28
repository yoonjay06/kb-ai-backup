package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "사용자 프로필 서류 체크 상태 변경 요청")
public record UserDocumentChecklistUpdateRequest(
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
