package com.kb.tradeon.service;

import com.kb.tradeon.client.LlmClient.HedgeDecisionResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * LlmReportService.applyHedgeRatioFloor()의 리스크등급별 헤지비율 하한선 가드레일 검증.
 * LlmReportService는 의존성(EcosClient, LlmClient 등)이 많아 전체를 인스턴스화하지 않고,
 * 필요한 의존성은 전부 null로 넘겨도 되는 이유: 이 메서드는 리스크등급과
 * HedgeDecisionResult만 사용하고 다른 필드는 건드리지 않기 때문.
 */
class LlmReportServiceGuardrailTest {

    private final LlmReportService service = new LlmReportService(
            null, null, null, null, null, null, null
    );

    @Test
    void raisesRatioToFloorWhenHighRiskAiRatioIsTooLow() {
        HedgeDecisionResult aiDecision = new HedgeDecisionResult(20, "medium", "AI raw reasoning", false);

        LlmReportService.HedgeGuardrailResult result =
                service.applyHedgeRatioFloor(aiDecision, VolatilityService.RiskGrade.HIGH);

        assertThat(result.hedgeRatioPct()).isEqualTo(50);
        assertThat(result.reasoning()).contains("가드레일").contains("50%");
    }

    @Test
    void keepsAiRatioWhenHighRiskAiRatioMeetsFloor() {
        HedgeDecisionResult aiDecision = new HedgeDecisionResult(70, "high", "AI raw reasoning", false);

        LlmReportService.HedgeGuardrailResult result =
                service.applyHedgeRatioFloor(aiDecision, VolatilityService.RiskGrade.HIGH);

        assertThat(result.hedgeRatioPct()).isEqualTo(70);
        assertThat(result.reasoning()).isEqualTo("AI raw reasoning");
    }

    @Test
    void raisesRatioToFloorWhenMediumRiskAiRatioIsTooLow() {
        HedgeDecisionResult aiDecision = new HedgeDecisionResult(5, "low", "AI raw reasoning", false);

        LlmReportService.HedgeGuardrailResult result =
                service.applyHedgeRatioFloor(aiDecision, VolatilityService.RiskGrade.MEDIUM);

        assertThat(result.hedgeRatioPct()).isEqualTo(20);
        assertThat(result.reasoning()).contains("가드레일").contains("20%");
    }

    @Test
    void neverRaisesRatioForLowRisk() {
        HedgeDecisionResult aiDecision = new HedgeDecisionResult(0, "low", "AI raw reasoning", false);

        LlmReportService.HedgeGuardrailResult result =
                service.applyHedgeRatioFloor(aiDecision, VolatilityService.RiskGrade.LOW);

        assertThat(result.hedgeRatioPct()).isEqualTo(0);
        assertThat(result.reasoning()).isEqualTo("AI raw reasoning");
    }

    @Test
    void doesNotApplyFloorWhenAiCallFellBackToDeterministicLogic() {
        // fallback=true인 경우는 이미 recommendedHedgeRatio()를 거친 값이므로
        // 가드레일이 다시 개입하면 안 됨 (예: 저위험이라 의도적으로 0%를 준 케이스 보호)
        // HedgeDecisionResult.fallback(...)은 client 패키지 전용(package-private)이라
        // 여기서는 public 생성자로 직접 생성함
        HedgeDecisionResult fallbackDecision = new HedgeDecisionResult(0, "fallback", "fallback reasoning", true);

        LlmReportService.HedgeGuardrailResult result =
                service.applyHedgeRatioFloor(fallbackDecision, VolatilityService.RiskGrade.HIGH);

        assertThat(result.hedgeRatioPct()).isEqualTo(0);
        assertThat(result.reasoning()).isEqualTo("fallback reasoning");
    }
}