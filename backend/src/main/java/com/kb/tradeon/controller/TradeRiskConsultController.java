package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ErrorResponse;
import com.kb.tradeon.dto.TradeRiskConsultRequest;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.service.LlmReportService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Trade Risk Consult", description = "무역 환리스크 상담 API")
@RestController
@RequestMapping("/api")
public class TradeRiskConsultController {

    private final LlmReportService llmReportService;

    public TradeRiskConsultController(LlmReportService llmReportService) {
        this.llmReportService = llmReportService;
    }

    @Operation(
            summary = "무역 환리스크 상담",
            description = "환율 수집, 변동성 계산, 기본 상품 매칭, LLM 리포트 생성 후 상담이력을 저장합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "상담 생성 성공",
                    content = @Content(schema = @Schema(implementation = TradeRiskConsultResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "요청 검증 실패",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class),
                            examples = @ExampleObject(
                                    value = """
                                            {
                                              "code": "VALIDATION_ERROR",
                                              "message": "요청 값이 올바르지 않습니다.",
                                              "errors": [
                                                {
                                                  "field": "tradeAmount",
                                                  "message": "tradeAmount는 0보다 커야 합니다."
                                                }
                                              ]
                                            }
                                            """
                            )
                    )
            )
    })
    @PostMapping("/trade-risk-consult")
    public TradeRiskConsultResponse consult(@Valid @RequestBody TradeRiskConsultRequest request) {
        return llmReportService.generateReport(request.tradeType(), request.tradeAmount());
    }
}
