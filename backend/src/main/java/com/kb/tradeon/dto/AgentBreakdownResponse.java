package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Multi-agent step summary")
public record AgentBreakdownResponse(
        @Schema(description = "Agent name", example = "RiskAnalysisAgent")
        String agentName,

        @Schema(description = "Whether fallback was used", example = "false")
        boolean fallback,

        @Schema(description = "Agent result summary")
        String summary
) {
}
