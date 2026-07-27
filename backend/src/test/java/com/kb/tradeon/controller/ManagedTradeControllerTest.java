package com.kb.tradeon.controller;

import com.kb.tradeon.dto.ManagedTradeResponse;
import com.kb.tradeon.dto.ManagedTradeStatusResponse;
import com.kb.tradeon.dto.ManagedTradeHistoryResponse;
import com.kb.tradeon.dto.ManagedTradeHistorySummaryResponse;
import com.kb.tradeon.dto.PortfolioCurrencyExposureResponse;
import com.kb.tradeon.dto.PortfolioRiskResponse;
import com.kb.tradeon.dto.TradeAlertResponse;
import com.kb.tradeon.dto.TradeDocumentChecklistItemResponse;
import com.kb.tradeon.dto.TradeTodayActionResponse;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManagedTradeController.class)
class ManagedTradeControllerTest {

    private static final String AUTH_HEADER = "Bearer test-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ManagedTradeService managedTradeService;

    @Test
    void createsManagedTrade() throws Exception {
        LocalDate settlementDate = LocalDate.now().plusMonths(2);
        given(managedTradeService.create(eq(AUTH_HEADER), any()))
                .willReturn(new ManagedTradeResponse(1L, "export", "US", "USD", 100000L, settlementDate, 1480.0, 1450.0, 3000000L, true, true, false, true, true, true, false, true, false, LocalDateTime.now()));

        mockMvc.perform(post("/api/trades")
                        .header("Authorization", AUTH_HEADER)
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
                                  "lossLimitKrw": 3000000,
                                  "alertEnabled": true,
                                  "hasContract": true,
                                  "hasLetterOfCredit": false,
                                  "settlementDateConfirmed": true,
                                  "sme": true,
                                  "paymentMethodConfirmed": true,
                                  "repeatTrade": false,
                                  "buyerCreditStable": true,
                                  "collateralAvailable": false
                                }
                                """.formatted(settlementDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tradeType").value("export"))
                .andExpect(jsonPath("$.country").value("US"))
                .andExpect(jsonPath("$.alertEnabled").value(true))
                .andExpect(jsonPath("$.hasContract").value(true))
                .andExpect(jsonPath("$.buyerCreditStable").value(true));
    }

    @Test
    void updatesManagedTrade() throws Exception {
        LocalDate settlementDate = LocalDate.now().plusMonths(2);
        given(managedTradeService.update(eq(AUTH_HEADER), eq(1L), any()))
                .willReturn(new ManagedTradeResponse(1L, "export", "US", "USD", 100000L, settlementDate, 1490.0, 1460.0, 2500000L, false, false, true, true, true, false, true, false, true, LocalDateTime.now()));

        mockMvc.perform(put("/api/trades/1")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tradeType": "export",
                                  "country": "US",
                                  "currency": "USD",
                                  "tradeAmount": 100000,
                                  "settlementDate": "%s",
                                  "targetRate": 1490,
                                  "warningRate": 1460,
                                  "lossLimitKrw": 2500000,
                                  "alertEnabled": false,
                                  "hasContract": false,
                                  "hasLetterOfCredit": true,
                                  "settlementDateConfirmed": true,
                                  "sme": true,
                                  "paymentMethodConfirmed": false,
                                  "repeatTrade": true,
                                  "buyerCreditStable": false,
                                  "collateralAvailable": true
                                }
                                """.formatted(settlementDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetRate").value(1490.0))
                .andExpect(jsonPath("$.alertEnabled").value(false))
                .andExpect(jsonPath("$.hasContract").value(false))
                .andExpect(jsonPath("$.collateralAvailable").value(true));

        verify(managedTradeService).update(eq(AUTH_HEADER), eq(1L), any());
    }

    @Test
    void returnsManagedTradeStatuses() throws Exception {
        LocalDate settlementDate = LocalDate.now().plusMonths(2);
        given(managedTradeService.findRecentStatuses(AUTH_HEADER))
                .willReturn(List.of(new ManagedTradeStatusResponse(1L, "export", "US", "USD", 100000L, settlementDate, 1480.9, 1478.0, 148090000, 147800000, 290000L, 0.06, "stable", "안정", "현재 설정 기준 안에서 관리되고 있습니다.", 0L, List.of("현재 환율과 목표환율 차이를 확인하세요."))));

        mockMvc.perform(get("/api/trades/statuses").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tradeId").value(1))
                .andExpect(jsonPath("$[0].status").value("stable"))
                .andExpect(jsonPath("$[0].statusLabel").value("안정"))
                .andExpect(jsonPath("$[0].changeFromPreviousKrw").value(290000))
                .andExpect(jsonPath("$[0].todayActions[0]").value("현재 환율과 목표환율 차이를 확인하세요."));

        verify(managedTradeService).findRecentStatuses(AUTH_HEADER);
    }

    @Test
    void returnsPortfolioRiskSummary() throws Exception {
        given(managedTradeService.getPortfolioRisk(AUTH_HEADER))
                .willReturn(new PortfolioRiskResponse(
                        2,
                        210000000L,
                        90000000L,
                        120000000L,
                        57.14,
                        "수출입 거래가 일부 상쇄되어 자연 헤지 효과가 확인됩니다.",
                        List.of(new PortfolioCurrencyExposureResponse(
                                "USD",
                                100000L,
                                40000L,
                                60000L,
                                "export",
                                1500.0,
                                210000000L,
                                90000000L,
                                120000000L,
                                57.14
                        ))
                ));

        mockMvc.perform(get("/api/trades/portfolio-risk").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tradeCount").value(2))
                .andExpect(jsonPath("$.totalNetExposureKrw").value(90000000))
                .andExpect(jsonPath("$.naturalHedgeReductionPct").value(57.14))
                .andExpect(jsonPath("$.currencyExposures[0].currency").value("USD"))
                .andExpect(jsonPath("$.currencyExposures[0].netDirection").value("export"));

        verify(managedTradeService).getPortfolioRisk(AUTH_HEADER);
    }

    @Test
    void deletesManagedTrade() throws Exception {
        mockMvc.perform(delete("/api/trades/1").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(managedTradeService).delete(AUTH_HEADER, 1L);
    }

    @Test
    void returnsManagedTradeHistory() throws Exception {
        LocalDate today = LocalDate.now();
        given(managedTradeService.findHistory(AUTH_HEADER, 1L, 30))
                .willReturn(List.of(new ManagedTradeHistoryResponse(today, 1480.0, 148000000L, -200000L, 300000L, "caution")));

        mockMvc.perform(get("/api/trades/1/history").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].snapshotDate").value(today.toString()))
                .andExpect(jsonPath("$[0].currentRate").value(1480.0))
                .andExpect(jsonPath("$[0].expectedKrwAmount").value(148000000))
                .andExpect(jsonPath("$[0].status").value("caution"));

        verify(managedTradeService).findHistory(AUTH_HEADER, 1L, 30);
    }

    @Test
    void returnsManagedTradeHistorySummary() throws Exception {
        given(managedTradeService.getHistorySummary(AUTH_HEADER, 1L))
                .willReturn(new ManagedTradeHistorySummaryResponse(148000000L, 147800000L, 146000000L, 145000000L, 200000L, 2000000L, 3000000L));

        mockMvc.perform(get("/api/trades/1/history/summary").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentExpectedKrwAmount").value(148000000))
                .andExpect(jsonPath("$.changeFromWeekAgoKrw").value(2000000));

        verify(managedTradeService).getHistorySummary(AUTH_HEADER, 1L);
    }

    @Test
    void updatesTodayAction() throws Exception {
        LocalDate today = LocalDate.now();
        given(managedTradeService.updateTodayAction(eq(AUTH_HEADER), eq(1L), eq(10L), any()))
                .willReturn(new TradeTodayActionResponse(10L, 1L, today, "선물환 견적 확인", true));

        mockMvc.perform(put("/api/trades/1/today-actions/10")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "checked": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.checked").value(true));

        verify(managedTradeService).updateTodayAction(eq(AUTH_HEADER), eq(1L), eq(10L), any());
    }

    @Test
    void returnsTradeAlerts() throws Exception {
        given(managedTradeService.findAlerts(AUTH_HEADER))
                .willReturn(List.of(new TradeAlertResponse(7L, 1L, "LOSS_LIMIT", "alert message", false, LocalDateTime.now())));

        mockMvc.perform(get("/api/trades/alerts").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].tradeId").value(1))
                .andExpect(jsonPath("$[0].read").value(false));

        verify(managedTradeService).findAlerts(AUTH_HEADER);
    }

    @Test
    void marksTradeAlertRead() throws Exception {
        given(managedTradeService.markAlertRead(AUTH_HEADER, 7L))
                .willReturn(new TradeAlertResponse(7L, 1L, "LOSS_LIMIT", "alert message", true, LocalDateTime.now()));

        mockMvc.perform(post("/api/trades/alerts/7/read").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.read").value(true));

        verify(managedTradeService).markAlertRead(AUTH_HEADER, 7L);
    }

    @Test
    void marksTradeAlertUnread() throws Exception {
        given(managedTradeService.markAlertUnread(AUTH_HEADER, 7L))
                .willReturn(new TradeAlertResponse(7L, 1L, "LOSS_LIMIT", "alert message", false, LocalDateTime.now()));

        mockMvc.perform(post("/api/trades/alerts/7/unread").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.read").value(false));

        verify(managedTradeService).markAlertUnread(AUTH_HEADER, 7L);
    }

    @Test
    void deletesTradeAlert() throws Exception {
        mockMvc.perform(delete("/api/trades/alerts/7").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(managedTradeService).deleteAlert(AUTH_HEADER, 7L);
    }

    @Test
    void returnsDocumentChecklist() throws Exception {
        LocalDateTime updatedAt = LocalDateTime.now();
        given(managedTradeService.findDocumentChecklist(AUTH_HEADER, 1L, "fx-insurance"))
                .willReturn(List.of(new TradeDocumentChecklistItemResponse(2L, 1L, "fx-insurance", "환변동보험", "수출입계약서", true, updatedAt)));

        mockMvc.perform(get("/api/trades/1/document-checklist")
                        .queryParam("productKey", "fx-insurance")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productKey").value("fx-insurance"))
                .andExpect(jsonPath("$[0].documentName").value("수출입계약서"))
                .andExpect(jsonPath("$[0].checked").value(true));

        verify(managedTradeService).findDocumentChecklist(AUTH_HEADER, 1L, "fx-insurance");
    }

    @Test
    void updatesDocumentChecklist() throws Exception {
        LocalDateTime updatedAt = LocalDateTime.now();
        given(managedTradeService.updateDocumentChecklist(eq(AUTH_HEADER), eq(1L), any()))
                .willReturn(new TradeDocumentChecklistItemResponse(2L, 1L, "fx-insurance", "환변동보험", "수출입계약서", true, updatedAt));

        mockMvc.perform(put("/api/trades/1/document-checklist")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productKey": "fx-insurance",
                                  "productName": "환변동보험",
                                  "documentName": "수출입계약서",
                                  "checked": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productKey").value("fx-insurance"))
                .andExpect(jsonPath("$.checked").value(true));

        verify(managedTradeService).updateDocumentChecklist(eq(AUTH_HEADER), eq(1L), any());
    }

    @Test
    void refreshesManagedTradeStatuses() throws Exception {
        given(managedTradeService.refreshAllTradeStatuses()).willReturn(3);

        mockMvc.perform(post("/api/trades/refresh-statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshedCount").value(3));

        verify(managedTradeService).refreshAllTradeStatuses();
    }
}
