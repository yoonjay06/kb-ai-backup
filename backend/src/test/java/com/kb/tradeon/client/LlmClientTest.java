package com.kb.tradeon.client;

import com.kb.tradeon.service.HedgeScenarioTool;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class LlmClientTest {

    @Test
    void returnsCleanFallbackReportWhenApiKeyIsBlank() {
        LlmClient client = new LlmClient(
                WebClient.builder(),
                mock(HedgeScenarioTool.class),
                "",
                "gemini-3-flash-preview",
                "gemini-3.5-flash"
        );

        LlmClient.LlmGenerationResult result = client.generateReport("prompt", "fallback report");

        assertThat(result.fallback()).isTrue();
        assertThat(result.text()).isEqualTo("fallback report");
        assertThat(result.text()).doesNotContain("GEMINI_API_KEY", "LLM 보강 생략");
    }
}
