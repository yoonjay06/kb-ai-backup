package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.service.ManagedTradeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManagedTradeController.class)
class ManagedTradeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ManagedTradeService managedTradeService;

    @Test
    void createsManagedTrade() throws Exception {
        LocalDate settlementDate = LocalDate.now().plusMonths(2);
        given(managedTradeService.create(org.mockito.ArgumentMatchers.any()))
                .willReturn(new ManagedTradeResponse(
                        1L,
                        "export",
                        "US",
                        "USD",
                        100000L,
                        settlementDate,
                        1480.0,
                        1450.0,
                        3000000L,
                        LocalDateTime.now()
                ));

        mockMvc.perform(post("/api/trades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tradeType": "export",
                                  "country": "US",
                                  "currency": "USD",
                                  "tradeAmount": 100000,
                                  "settlementDate": "%s",
                                  "targetRate": 1480,
                                  "warningRate": 1450,
                                  "lossLimitKrw": 3000000
                                }
                                """.formatted(settlementDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tradeType").value("export"))
                .andExpect(jsonPath("$.country").value("US"));
    }

    @Test
    void returnsManagedTradeStatuses() throws Exception {
        LocalDate settlementDate = LocalDate.now().plusMonths(2);
        given(managedTradeService.findRecentStatuses())
                .willReturn(List.of(new ManagedTradeStatusResponse(
                        1L,
                        "export",
                        "US",
                        "USD",
                        100000L,
                        settlementDate,
                        1480.9,
                        1478.0,
                        148090000,
                        147800000,
                        290000L,
                        0.06,
                        "stable",
                        "안정",
                        "현재는 설정한 기준 안에서 관리되고 있습니다.",
                        0L,
                        List.of("현재 환율과 목표환율 차이를 확인하세요.")
                )));

        mockMvc.perform(get("/api/trades/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tradeId").value(1))
                .andExpect(jsonPath("$[0].status").value("stable"))
                .andExpect(jsonPath("$[0].statusLabel").value("안정"))
                .andExpect(jsonPath("$[0].changeFromPreviousKrw").value(290000))
                .andExpect(jsonPath("$[0].todayActions[0]").value("현재 환율과 목표환율 차이를 확인하세요."));

        verify(managedTradeService).findRecentStatuses();
    }

    @Test
    void deletesManagedTrade() throws Exception {
        mockMvc.perform(delete("/api/trades/1"))
                .andExpect(status().isOk());

        verify(managedTradeService).delete(1L);
    }
}
