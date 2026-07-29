package com.kb.tradeon.client;

import com.kb.tradeon.service.HedgeScenarioTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class LlmClient {

    private static final int MAX_ROUNDS = 2;
    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final WebClient webClient;
    private final HedgeScenarioTool hedgeScenarioTool;
    private final String apiKey;
    private final String model;
    private final List<String> fallbackModels;

    public LlmClient(
            WebClient.Builder builder,
            HedgeScenarioTool hedgeScenarioTool,
            @Value("${gemini.api-key}") String apiKey,
            @Value("${gemini.model}") String model,
            @Value("${gemini.fallback-models:}") String fallbackModels
    ) {
        this.webClient = builder.baseUrl("https://generativelanguage.googleapis.com").build();
        this.hedgeScenarioTool = hedgeScenarioTool;
        this.apiKey = apiKey;
        this.model = model;
        this.fallbackModels = Arrays.stream(fallbackModels.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .filter(value -> !value.equals(model))
                .toList();
    }

    public LlmGenerationResult generateReport(String prompt, String fallbackReport) {
        return generateReport(prompt, fallbackReport, "");
    }

    public LlmGenerationResult generateReport(String prompt, String fallbackReport, String verificationFacts) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key is blank. using fallback report.");
            return LlmGenerationResult.fallback(fallbackReport);
        }

        try {
            LlmGenerationResult draft = generateWithToolLoop(prompt);
            return verifyReport(draft, verificationFacts);
        } catch (WebClientResponseException.TooManyRequests e) {
            log.warn("Gemini API rate limit exceeded. using fallback report.", e);
            return LlmGenerationResult.fallback(fallbackReport);
        } catch (Exception e) {
            log.warn("Gemini report generation failed. using fallback report. cause={}", failureCause(e), e);
            return LlmGenerationResult.fallback(fallbackReport);
        }
    }

    public LlmGenerationResult generateAgentText(String prompt, String fallbackText) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key is blank. using agent fallback.");
            return LlmGenerationResult.fallback(fallbackText);
        }

        try {
            Map<String, Object> response = callGenerateContentWithoutTools(List.of(
                    content("user", List.of(Map.of("text", prompt)))
            ));
            Map<String, Object> modelContent = firstCandidateContent(response);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> parts = (List<Map<String, Object>>) modelContent.getOrDefault("parts", List.of());
            String text = extractText(parts);
            if (text.isBlank()) {
                return LlmGenerationResult.fallback(fallbackText);
            }
            return new LlmGenerationResult(text, false, List.of());
        } catch (Exception e) {
            log.warn("Gemini agent call failed. using fallback. cause={}", failureCause(e), e);
            return LlmGenerationResult.fallback(fallbackText);
        }
    }

    public HedgeDecisionResult decideHedgeStrategy(String prompt, int fallbackRatioPct, String fallbackReasoning) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key is blank. using hedge decision fallback.");
            return HedgeDecisionResult.fallback(fallbackRatioPct, fallbackReasoning);
        }

        try {
            Map<String, Object> response = callGenerateContentWithTools(
                    List.of(content("user", List.of(Map.of("text", prompt)))),
                    List.of(hedgeDecisionToolDeclaration()),
                    0.2
            );
            Map<String, Object> modelContent = firstCandidateContent(response);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> parts = (List<Map<String, Object>>) modelContent.getOrDefault("parts", List.of());
            Map<String, Object> functionCall = findFunctionCall(parts);
            if (functionCall != null && "decide_hedge_strategy".equals(String.valueOf(functionCall.get("name")))) {
                @SuppressWarnings("unchecked")
                Map<String, Object> args = (Map<String, Object>) functionCall.getOrDefault("args", Map.of());
                Integer ratio = integerArg(args, "hedge_ratio_pct");
                String confidence = String.valueOf(args.getOrDefault("confidence", "medium"));
                String reasoning = String.valueOf(args.getOrDefault("reasoning", fallbackReasoning));
                if (ratio != null && ratio >= 0 && ratio <= 100) {
                    return new HedgeDecisionResult(ratio, confidence, reasoning, false);
                }
            }

            String text = extractText(parts);
            Integer parsedRatio = parseHedgeRatio(text);
            if (parsedRatio != null && parsedRatio >= 0 && parsedRatio <= 100) {
                return new HedgeDecisionResult(parsedRatio, "medium", text.isBlank() ? fallbackReasoning : text, false);
            }
        } catch (Exception e) {
            log.warn("Gemini hedge decision failed. using fallback. cause={}", failureCause(e), e);
        }
        return HedgeDecisionResult.fallback(fallbackRatioPct, fallbackReasoning);
    }

    private String failureCause(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getClass().getSimpleName();
    }

    @SuppressWarnings("unchecked")
    private LlmGenerationResult generateWithToolLoop(String prompt) {
        List<Map<String, Object>> contents = new ArrayList<>();
        List<String> toolCalls = new ArrayList<>();
        contents.add(content("user", List.of(Map.of("text", prompt))));

        for (int round = 0; round < MAX_ROUNDS; round++) {
            Map<String, Object> response = callGenerateContent(contents);
            Map<String, Object> modelContent = firstCandidateContent(response);
            List<Map<String, Object>> parts = (List<Map<String, Object>>) modelContent.getOrDefault("parts", List.of());

            Map<String, Object> functionCall = findFunctionCall(parts);
            if (functionCall == null) {
                String text = extractText(parts);
                if (!text.isBlank()) {
                    return new LlmGenerationResult(text, false, toolCalls);
                }
                throw new IllegalStateException("Gemini 응답에 text/functionCall이 없습니다: " + response);
            }

            contents.add(modelContent);
            Map<String, Object> functionResponse = executeFunctionCall(functionCall);
            toolCalls.add(String.valueOf(functionCall.get("name")));
            log.info("Gemini requested tool call. round={}, tool={}", round + 1, functionCall.get("name"));
            contents.add(content("user", List.of(Map.of("functionResponse", functionResponse))));
        }

        String text = extractText(((List<Map<String, Object>>) firstCandidateContent(callGenerateContent(contents))
                .getOrDefault("parts", List.of())));
        if (text.isBlank()) {
            throw new IllegalStateException("Gemini 최종 응답 text가 비어 있습니다.");
        }
        return new LlmGenerationResult(text, false, toolCalls);
    }

    private Map<String, Object> callGenerateContent(List<Map<String, Object>> contents) {
        return callGenerateContent(contents, true);
    }

    private Map<String, Object> callGenerateContentWithoutTools(List<Map<String, Object>> contents) {
        return callGenerateContent(contents, false);
    }

    private Map<String, Object> callGenerateContentWithTools(
            List<Map<String, Object>> contents,
            List<Map<String, Object>> tools,
            double temperature
    ) {
        RuntimeException lastException = null;
        for (String candidateModel : candidateModels()) {
            try {
                log.info("calling Gemini generateContent with custom tools. model={}", candidateModel);
                return callGenerateContent(candidateModel, contents, tools, temperature);
            } catch (WebClientResponseException.NotFound | WebClientResponseException.ServiceUnavailable e) {
                log.warn("Gemini model failed. model={}, status={}", candidateModel, e.getStatusCode());
                lastException = e;
            }
        }

        if (lastException != null) {
            throw lastException;
        }
        throw new IllegalStateException("No callable Gemini model is available.");
    }

    private Map<String, Object> callGenerateContent(List<Map<String, Object>> contents, boolean toolsEnabled) {
        RuntimeException lastException = null;
        for (String candidateModel : candidateModels()) {
            try {
                log.info("calling Gemini generateContent. model={}", candidateModel);
                return callGenerateContent(candidateModel, contents, toolsEnabled);
            } catch (WebClientResponseException.NotFound | WebClientResponseException.ServiceUnavailable e) {
                log.warn("Gemini model failed. model={}, status={}", candidateModel, e.getStatusCode());
                lastException = e;
            }
        }

        if (lastException != null) {
            throw lastException;
        }
        throw new IllegalStateException("호출 가능한 Gemini 모델이 없습니다.");
    }

    private Map<String, Object> callGenerateContent(String modelName, List<Map<String, Object>> contents, boolean toolsEnabled) {
        List<Map<String, Object>> tools = toolsEnabled ? List.of(toolDeclaration()) : List.of();
        return callGenerateContent(modelName, contents, tools, toolsEnabled ? 0.3 : 0.1);
    }

    private Map<String, Object> callGenerateContent(
            String modelName,
            List<Map<String, Object>> contents,
            List<Map<String, Object>> tools,
            double temperature
    ) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("contents", contents);
        if (tools != null && !tools.isEmpty()) {
            request.put("tools", tools);
        }
        request.put("generationConfig", Map.of(
                "temperature", temperature,
                "maxOutputTokens", 3000
        ));

        return webClient.post()
                .uri("/v1beta/models/{model}:generateContent", modelName)
                .header("x-goog-api-key", apiKey)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .timeout(Duration.ofSeconds(20))
                .block();
    }

    private Integer integerArg(Map<String, Object> args, String name) {
        Object value = args.get(name);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Integer parseHedgeRatio(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Matcher matcher = Pattern.compile("\"?hedge_ratio_pct\"?\\s*[:=]\\s*(\\d{1,3})").matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        matcher = Pattern.compile("(\\d{1,3})\\s*%").matcher(text);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return null;
    }

    private LlmGenerationResult verifyReport(LlmGenerationResult draft, String verificationFacts) {
        if (verificationFacts == null || verificationFacts.isBlank()) {
            return draft;
        }

        try {
            Map<String, Object> response = callGenerateContentWithoutTools(List.of(
                    content("user", List.of(Map.of("text", buildVerificationPrompt(draft.text(), verificationFacts))))
            ));
            Map<String, Object> modelContent = firstCandidateContent(response);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> parts = (List<Map<String, Object>>) modelContent.getOrDefault("parts", List.of());
            String verifiedText = extractText(parts);
            if (verifiedText.isBlank()) {
                log.warn("Gemini verifier returned blank text. using draft report.");
                return draft;
            }

            List<String> toolCalls = new ArrayList<>(draft.toolCalls());
            toolCalls.add("verify_report_facts");
            return new LlmGenerationResult(verifiedText, false, toolCalls);
        } catch (Exception e) {
            log.warn("Gemini verifier failed. using draft report. cause={}", failureCause(e), e);
            return draft;
        }
    }

    private String buildVerificationPrompt(String draftReport, String verificationFacts) {
        return """
                당신은 KB 무역 환리스크 리포트 검증자입니다.
                아래 [확정 사실]에 있는 숫자와 문구만 기준으로 [초안 리포트]를 검증하세요.

                규칙:
                - 초안의 환율, 금액, 변동성, VaR, CVaR, 헤지 비율, 추천 상품 숫자가 확정 사실과 다르면 확정 사실 기준으로 수정하세요.
                - 확정 사실에 없는 숫자를 새로 만들지 마세요.
                - 과장된 표현이나 신청 보장 표현은 제거하세요.
                - 최종 사용자가 볼 한국어 리포트 본문만 반환하세요.

                [확정 사실]
                %s

                [초안 리포트]
                %s
                """.formatted(verificationFacts, draftReport);
    }

    private List<String> candidateModels() {
        List<String> models = new ArrayList<>();
        models.add(model);
        models.addAll(fallbackModels);
        return models;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> firstCandidateContent(Map<String, Object> response) {
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalStateException("Gemini candidates가 비어 있습니다: " + response);
        }
        return (Map<String, Object>) candidates.get(0).get("content");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findFunctionCall(List<Map<String, Object>> parts) {
        return parts.stream()
                .filter(part -> part.containsKey("functionCall"))
                .map(part -> (Map<String, Object>) part.get("functionCall"))
                .findFirst()
                .orElse(null);
    }

    private String extractText(List<Map<String, Object>> parts) {
        return parts.stream()
                .filter(part -> part.get("text") != null)
                .map(part -> String.valueOf(part.get("text")))
                .reduce("", (left, right) -> left + right);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> executeFunctionCall(Map<String, Object> functionCall) {
        String name = String.valueOf(functionCall.get("name"));
        Map<String, Object> args = (Map<String, Object>) functionCall.getOrDefault("args", Map.of());

        if (!"simulate_hedge_scenarios".equals(name)) {
            throw new IllegalArgumentException("지원하지 않는 Gemini functionCall입니다: " + name);
        }

        Map<String, Object> functionResponse = new LinkedHashMap<>();
        functionResponse.put("name", name);
        if (functionCall.get("id") != null) {
            functionResponse.put("id", functionCall.get("id"));
        }
        functionResponse.put("response", Map.of("result", hedgeScenarioTool.simulateHedgeScenarios(args)));
        return functionResponse;
    }

    private Map<String, Object> content(String role, List<Map<String, Object>> parts) {
        return Map.of(
                "role", role,
                "parts", parts
        );
    }

    private Map<String, Object> toolDeclaration() {
        return Map.of(
                "functionDeclarations", List.of(
                        Map.of(
                                "name", "simulate_hedge_scenarios",
                                "description", "현재 환율, 연환산 변동성, 거래금액을 기반으로 단순 헤지 시나리오를 계산한다.",
                                "parameters", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "currentRate", Map.of(
                                                        "type", "number",
                                                        "description", "최신 USD/KRW 환율"
                                                ),
                                                "annualizedVolatilityPct", Map.of(
                                                        "type", "number",
                                                        "description", "연환산 변동성 퍼센트 값"
                                                ),
                                                "tradeAmount", Map.of(
                                                        "type", "number",
                                                        "description", "거래금액"
                                                ),
                                                "tradeType", Map.of(
                                                        "type", "string",
                                                        "description", "거래 유형",
                                                        "enum", List.of("export", "import")
                                                )
                                        ),
                                        "required", List.of("currentRate", "annualizedVolatilityPct", "tradeAmount", "tradeType")
                                )
                        )
                )
        );
    }

    private Map<String, Object> hedgeDecisionToolDeclaration() {
        return Map.of(
                "functionDeclarations", List.of(
                        Map.of(
                                "name", "decide_hedge_strategy",
                                "description", "Decide hedge ratio and reasoning from provided risk metrics.",
                                "parameters", Map.of(
                                        "type", "object",
                                        "properties", Map.of(
                                                "hedge_ratio_pct", Map.of(
                                                        "type", "integer",
                                                        "description", "Recommended hedge ratio from 0 to 100"
                                                ),
                                                "confidence", Map.of(
                                                        "type", "string",
                                                        "enum", List.of("high", "medium", "low")
                                                ),
                                                "reasoning", Map.of(
                                                        "type", "string",
                                                        "description", "Short decision reasoning"
                                                )
                                        ),
                                        "required", List.of("hedge_ratio_pct", "confidence", "reasoning")
                                )
                        )
                )
        );
    }

    public record LlmGenerationResult(String text, boolean fallback, List<String> toolCalls) {
        static LlmGenerationResult fallback(String text) {
            return new LlmGenerationResult(text, true, List.of());
        }
    }

    public record HedgeDecisionResult(
            int hedgeRatioPct,
            String confidence,
            String reasoning,
            boolean fallback
    ) {
        static HedgeDecisionResult fallback(int hedgeRatioPct, String reasoning) {
            return new HedgeDecisionResult(hedgeRatioPct, "fallback", reasoning, true);
        }
    }
}
