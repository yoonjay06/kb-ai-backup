package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "API 오류 응답")
public record ErrorResponse(
        @Schema(description = "오류 코드", example = "VALIDATION_ERROR")
        String code,

        @Schema(description = "오류 메시지", example = "요청 값이 올바르지 않습니다.")
        String message,

        @Schema(description = "필드별 오류 목록")
        List<FieldErrorResponse> errors
) {
    public static ErrorResponse of(String code, String message, List<FieldErrorResponse> errors) {
        return new ErrorResponse(code, message, errors);
    }

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, List.of());
    }

    @Schema(description = "필드 오류")
    public record FieldErrorResponse(
            @Schema(description = "오류 필드", example = "tradeAmount")
            String field,

            @Schema(description = "오류 메시지", example = "tradeAmount는 0보다 커야 합니다.")
            String message
    ) {
    }
}
