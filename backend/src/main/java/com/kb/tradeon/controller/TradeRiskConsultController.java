package com.kb.tradeon.controller;

import com.kb.tradeon.dto.TradeRiskConsultRequest;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.service.LlmReportService;
import io.swagger.v3.oas.annotations.Operation;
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

    @Operation(summary = "무역 환리스크 상담", description = "환율 수집, 변동성 계산, 기본 상품 매칭 후 LLM 리포트를 생성합니다.")
    @PostMapping("/trade-risk-consult")
    public TradeRiskConsultResponse consult(@Valid @RequestBody TradeRiskConsultRequest request) {
        return llmReportService.generateReport(request.tradeType(), request.tradeAmount());
    }
}
