package com.kb.tradeon.client;

import com.kb.tradeon.service.HedgeScenarioTool;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.channels.ClosedChannelException;
import java.util.concurrent.atomic.AtomicInteger;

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

    @Test
    void verifiesGeneratedReportAgainstFactsWhenGeminiSucceeds() {
        AtomicInteger calls = new AtomicInteger();
        WebClient.Builder builder = WebClient.builder()
                .exchangeFunction(request -> {
                    String body = calls.incrementAndGet() == 1
                            ? geminiTextResponse("draft report with wrong number")
                            : geminiTextResponse("verified report with fixed number");
                    return Mono.just(ClientResponse.create(HttpStatus.OK)
                            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                            .body(body)
                            .build());
                });
        LlmClient client = new LlmClient(
                builder,
                mock(HedgeScenarioTool.class),
                "test-api-key",
                "gemini-test",
                ""
        );

        LlmClient.LlmGenerationResult result = client.generateReport(
                "generator prompt",
                "fallback report",
                "확정 사실: VaR 금액 3,807,000원"
        );

        assertThat(calls).hasValue(2);
        assertThat(result.fallback()).isFalse();
        assertThat(result.text()).isEqualTo("verified report with fixed number");
        assertThat(result.toolCalls()).containsExactly("verify_report_facts");
    }

    @Test
    void keepsDraftReportWhenVerifierReturnsBlankText() {
        AtomicInteger calls = new AtomicInteger();
        WebClient.Builder builder = WebClient.builder()
                .exchangeFunction(request -> {
                    String body = calls.incrementAndGet() == 1
                            ? geminiTextResponse("draft report")
                            : geminiTextResponse("");
                    return Mono.just(ClientResponse.create(HttpStatus.OK)
                            .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                            .body(body)
                            .build());
                });
        LlmClient client = new LlmClient(
                builder,
                mock(HedgeScenarioTool.class),
                "test-api-key",
                "gemini-test",
                ""
        );

        LlmClient.LlmGenerationResult result = client.generateReport(
                "generator prompt",
                "fallback report",
                "확정 사실"
        );

        assertThat(calls).hasValue(2);
        assertThat(result.fallback()).isFalse();
        assertThat(result.text()).isEqualTo("draft report");
        assertThat(result.toolCalls()).isEmpty();
    }

    @Test
    void keepsDraftReportWhenVerifierFails() {
        AtomicInteger calls = new AtomicInteger();
        WebClient.Builder builder = WebClient.builder()
                .exchangeFunction(request -> {
                    if (calls.incrementAndGet() == 1) {
                        return Mono.just(ClientResponse.create(HttpStatus.OK)
                                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                                .body(geminiTextResponse("draft report"))
                                .build());
                    }
                    return Mono.error(new WebClientRequestException(
                            new ClosedChannelException(),
                            request.method(),
                            URI.create("https://generativelanguage.googleapis.com/test"),
                            request.headers()
                    ));
                });
        LlmClient client = new LlmClient(
                builder,
                mock(HedgeScenarioTool.class),
                "test-api-key",
                "gemini-test",
                ""
        );

        LlmClient.LlmGenerationResult result = client.generateReport(
                "generator prompt",
                "fallback report",
                "확정 사실"
        );

        assertThat(calls).hasValue(2);
        assertThat(result.fallback()).isFalse();
        assertThat(result.text()).isEqualTo("draft report");
        assertThat(result.toolCalls()).isEmpty();
    }

    private String geminiTextResponse(String text) {
        return """
                {
                  "candidates": [
                    {
                      "content": {
                        "role": "model",
                        "parts": [
                          { "text": "%s" }
                        ]
                      }
                    }
                  ]
                }
                """.formatted(text);
    }
}
