package com.kb.tradeon.controller;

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
import static org.mockito.ArgumentMatchers.eq;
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
        given(llmReportService.generateReport("export", 100000L))
                .willReturn(new TradeRiskConsultResponse(
                        1L,
                        "export",
                        100000L,
                        1480.9,
                        8.9,
                        "중위험",
                        1442.83,
                        1518.97,
                        3807000L,
                        40,
                        List.of("선물환 만기일 확인"),
                        List.of("선물환 견적 확인"),
                        List.of(),
                        false,
                        List.of("simulate_hedge_scenarios"),
                        "상담 리포트"
                ));

        mockMvc.perform(post("/api/trade-risk-consult")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tradeType": "export",
                                  "tradeAmount": 100000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultHistoryId").value(1))
                .andExpect(jsonPath("$.tradeType").value("export"))
                .andExpect(jsonPath("$.tradeAmount").value(100000))
                .andExpect(jsonPath("$.riskGrade").value("중위험"))
                .andExpect(jsonPath("$.estimatedExposureKrw").value(3807000))
                .andExpect(jsonPath("$.recommendedHedgeRatioPct").value(40))
                .andExpect(jsonPath("$.actionItems[0]").value("선물환 만기일 확인"))
                .andExpect(jsonPath("$.llmFallback").value(false))
                .andExpect(jsonPath("$.llmToolCalls[0]").value("simulate_hedge_scenarios"))
                .andExpect(jsonPath("$.report").value("상담 리포트"));

        verify(llmReportService).generateReport(eq("export"), eq(100000L));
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
