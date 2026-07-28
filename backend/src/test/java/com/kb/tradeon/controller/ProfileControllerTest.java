package com.kb.tradeon.controller;

import com.kb.tradeon.dto.UserDocumentChecklistItemResponse;
import com.kb.tradeon.service.UserDocumentChecklistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

    private static final String AUTH_HEADER = "Bearer test-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserDocumentChecklistService userDocumentChecklistService;

    @Test
    void returnsProfileDocumentChecklist() throws Exception {
        given(userDocumentChecklistService.findChecklist(AUTH_HEADER))
                .willReturn(List.of(new UserDocumentChecklistItemResponse(
                        1L,
                        "fx-insurance",
                        "환변동보험",
                        "사업자등록증",
                        true,
                        LocalDateTime.now()
                )));

        mockMvc.perform(get("/api/profile/document-checklist").header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productKey").value("fx-insurance"))
                .andExpect(jsonPath("$[0].documentName").value("사업자등록증"))
                .andExpect(jsonPath("$[0].checked").value(true));

        verify(userDocumentChecklistService).findChecklist(AUTH_HEADER);
    }

    @Test
    void updatesProfileDocumentChecklist() throws Exception {
        given(userDocumentChecklistService.updateChecklist(eq(AUTH_HEADER), any()))
                .willReturn(new UserDocumentChecklistItemResponse(
                        1L,
                        "fx-insurance",
                        "환변동보험",
                        "사업자등록증",
                        true,
                        LocalDateTime.now()
                ));

        mockMvc.perform(put("/api/profile/document-checklist")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productKey": "fx-insurance",
                                  "productName": "환변동보험",
                                  "documentName": "사업자등록증",
                                  "checked": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productKey").value("fx-insurance"))
                .andExpect(jsonPath("$.checked").value(true));

        verify(userDocumentChecklistService).updateChecklist(eq(AUTH_HEADER), any());
    }
}
