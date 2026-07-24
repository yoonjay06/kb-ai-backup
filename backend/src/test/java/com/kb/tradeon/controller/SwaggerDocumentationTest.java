package com.kb.tradeon.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openApiIncludesTradeRiskConsultEndpoint() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/trade-risk-consult'].post").exists())
                .andExpect(jsonPath("$.paths['/api/trades'].post").exists())
                .andExpect(jsonPath("$.paths['/api/trades'].get").exists())
                .andExpect(jsonPath("$.paths['/api/trades/statuses'].get").exists())
                .andExpect(jsonPath("$.paths['/api/trades/{id}/status'].get").exists())
                .andExpect(jsonPath("$.components.schemas.TradeRiskConsultRequest").exists())
                .andExpect(jsonPath("$.components.schemas.TradeRiskConsultResponse").exists())
                .andExpect(jsonPath("$.components.schemas.ManagedTradeRequest").exists())
                .andExpect(jsonPath("$.components.schemas.ManagedTradeStatusResponse").exists())
                .andExpect(jsonPath("$.components.schemas.ErrorResponse").exists());
    }
}
