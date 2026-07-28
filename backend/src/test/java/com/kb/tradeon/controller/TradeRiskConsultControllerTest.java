package com.kb.tradeon.controller;

import com.kb.tradeon.dto.AgentBreakdownResponse;
import com.kb.tradeon.dto.ProductRecommendationResponse;
import com.kb.tradeon.dto.HedgeScenarioResponse;
import com.kb.tradeon.dto.RiskMetricResponse;
import com.kb.tradeon.dto.RiskResponsePlanStepResponse;
import com.kb.tradeon.dto.TradeRiskConsultRequest;
import com.kb.tradeon.dto.TradeRiskConsultResponse;
import com.kb.tradeon.service.LlmReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TradeRiskConsultController.class)
class TradeRiskConsultControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LlmReportService llmReportService;

    @Test
    void consultReturnsTradeRiskReport() throws Exception {
        given(llmReportService.generateReport(any(TradeRiskConsultRequest.class)))
                .willReturn(new TradeRiskConsultResponse(
                        1L,
                        "export",
                        100000L,
                        "USD",
                        1480.9,
                        8.9,
                        "중위험",
                        1442.83,
                        1518.97,
                        List.of(1478.0, 1480.9),
                        3807000L,
                        new RiskMetricResponse(95, 30, 21, 0.8, 1.1, 3.67, 5.04, 3807000L, 5220000L),
                        40,
                        List.of("선물환 만기일 확인"),
                        List.of("선물환 견적 확인"),
                        List.of(new ProductRecommendationResponse(
                                1L,
                                "환변동보험",
                                "both",
                                "수출입 계약과 외화 결제 예정 금액이 있는 기업 대상",
                                "환율 변동 손실을 보험으로 보전하는 상품",
                                "신청 가능성 높음",
                                List.of("계약서를 보유하고 있어 기본 거래 증빙이 가능합니다."),
                                List.of(),
                                List.of("수출입계약서", "사업자등록증"),
                                90,
                                "필수 조건이 대부분 충족되어 상담/신청 준비 단계로 볼 수 있습니다."
                        )),
                        false,
                        List.of(new HedgeScenarioResponse("30% forward", 30, -2600000L, 3100000L, null)),
                        List.of(new RiskResponsePlanStepResponse("D-14", "high", "선물환 견적 확인", "95% VaR 기준")),
                        18.4,
                        "AI hedge decision reasoning",
                        List.of(new AgentBreakdownResponse("RiskAnalysisAgent", false, "risk summary")),
                        List.of("simulate_hedge_scenarios"),
                        "상담 리포트"
                ));

        mockMvc.perform(post("/api/trade-risk-consult")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tradeType": "export",
                                  "tradeAmount": 100000,
                                  "currency": "USD",
                                  "settlementDate": "2026-09-30",
                                  "hasContract": true,
                                  "hasLetterOfCredit": false,
                                  "settlementDateConfirmed": true,
                                  "sme": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultHistoryId").value(1))
                .andExpect(jsonPath("$.tradeType").value("export"))
                .andExpect(jsonPath("$.tradeAmount").value(100000))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.riskGrade").value("중위험"))
                .andExpect(jsonPath("$.estimatedExposureKrw").value(3807000))
                .andExpect(jsonPath("$.riskMetrics.varKrw").value(3807000))
                .andExpect(jsonPath("$.riskMetrics.cvarKrw").value(5220000))
                .andExpect(jsonPath("$.recommendedHedgeRatioPct").value(40))
                .andExpect(jsonPath("$.actionItems[0]").value("선물환 만기일 확인"))
                .andExpect(jsonPath("$.recommendedProducts[0].applicationLikelihood").value("신청 가능성 높음"))
                .andExpect(jsonPath("$.recommendedProducts[0].documentChecklist[0]").value("수출입계약서"))
                .andExpect(jsonPath("$.recommendedProducts[0].readinessScore").value(90))
                .andExpect(jsonPath("$.recommendedProducts[0].nextStep").value("필수 조건이 대부분 충족되어 상담/신청 준비 단계로 볼 수 있습니다."))
                .andExpect(jsonPath("$.llmFallback").value(false))
                .andExpect(jsonPath("$.hedgeScenarios[0].label").value("30% forward"))
                .andExpect(jsonPath("$.hedgeScenarios[0].hedgeRatioPct").value(30))
                .andExpect(jsonPath("$.riskResponsePlan[0].phase").value("D-14"))
                .andExpect(jsonPath("$.spikeProbabilityPct").value(18.4))
                .andExpect(jsonPath("$.hedgeDecisionReasoning").value("AI hedge decision reasoning"))
                .andExpect(jsonPath("$.agentBreakdown[0].agentName").value("RiskAnalysisAgent"))
                .andExpect(jsonPath("$.llmToolCalls[0]").value("simulate_hedge_scenarios"))
                .andExpect(jsonPath("$.report").value("상담 리포트"));

        verify(llmReportService).generateReport(any(TradeRiskConsultRequest.class));
    }

    @Test
    void consultRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/trade-risk-consult")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tradeType": "domestic",
                                  "tradeAmount": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors", hasSize(2)));

        verifyNoInteractions(llmReportService);
    }
}
