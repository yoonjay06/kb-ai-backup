package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeFinanceProduct;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "추천 무역금융상품 응답")
public record ProductRecommendationResponse(
        @Schema(description = "상품 ID", example = "1")
        Long id,

        @Schema(description = "상품명", example = "수출환어음매입")
        String name,

        @Schema(description = "거래 유형", example = "export")
        String tradeType,

        @Schema(description = "가입/이용 조건", example = "수출신용장 또는 계약서 보유 시 이용 가능")
        String eligibilityNote,

        @Schema(description = "상품 설명", example = "수출대금을 결제일 이전에 미리 현금화하는 상품")
        String description,

        @Schema(description = "신청 가능성", example = "신청 가능성 높음")
        String applicationLikelihood,

        @Schema(description = "신청 가능성 판단 이유")
        List<String> eligibilityReasons,

        @Schema(description = "부족한 조건")
        List<String> missingConditions,

        @Schema(description = "필요 서류 체크리스트")
        List<String> documentChecklist,

        @Schema(description = "신청 준비 점수", example = "85")
        int readinessScore,

        @Schema(description = "다음 실행 제안", example = "필수 서류를 갖춘 뒤 은행 상담을 진행하세요.")
        String nextStep
) {
    public static ProductRecommendationResponse from(TradeFinanceProduct product) {
        return from(product, ProductEligibilityCriteria.defaultCriteria());
    }

    public static ProductRecommendationResponse from(TradeFinanceProduct product, ProductEligibilityCriteria criteria) {
        EligibilityDecision decision = decide(product, criteria);
        return new ProductRecommendationResponse(
                product.getId(),
                product.getName(),
                product.getTradeType(),
                product.getEligibilityNote(),
                product.getDescription(),
                decision.label(),
                decision.reasons(),
                decision.missingConditions(),
                documentChecklist(product),
                decision.readinessScore(),
                decision.nextStep()
        );
    }

    private static EligibilityDecision decide(TradeFinanceProduct product, ProductEligibilityCriteria criteria) {
        String name = product.getName();
        List<String> reasons = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        if (criteria.isContractReady()) {
            reasons.add("계약서를 보유하고 있어 기본 거래 증빙이 가능합니다.");
        } else {
            missing.add("수출입계약서");
        }

        if (name.contains("수출환어음매입")) {
            if (criteria.isLetterOfCreditReady()) {
                reasons.add("신용장을 보유하고 있어 매입 심사에 유리합니다.");
            } else if (!criteria.isContractReady()) {
                missing.add("수출신용장 또는 수출계약서");
            }
            if (!criteria.isSettlementDateConfirmed()) {
                missing.add("대금 수령 예정일 확정");
            }
        } else if (name.contains("환변동보험")) {
            if (criteria.isSme()) {
                reasons.add("중소기업 조건에 해당해 정책성 상품 검토에 적합합니다.");
            }
            if (!criteria.isSettlementDateConfirmed()) {
                missing.add("결제 예정일 확정");
            }
        } else if (name.contains("무역금융대출")) {
            if (!criteria.isSme()) {
                missing.add("중소기업 여부 확인");
            }
            if (!criteria.isSettlementDateConfirmed()) {
                missing.add("결제 예정일 확정");
            }
        } else if (name.contains("수입신용장")) {
            if (!criteria.isContractReady()) {
                missing.add("수입계약서");
            }
            if (!criteria.isSettlementDateConfirmed()) {
                missing.add("선적/결제 조건 확정");
            }
        } else if (name.contains("단기수출보험")) {
            if (criteria.daysUntilSettlementOrDefault() > 730) {
                missing.add("결제기간 2년 이내 조건");
            }
            if (!criteria.isContractReady()) {
                missing.add("수출계약서");
            }
        }

        if (criteria.isPaymentMethodConfirmed()) {
            reasons.add("결제 방식이 확정되어 상품 심사에 필요한 지급/수령 조건 확인이 가능합니다.");
        } else if (Boolean.FALSE.equals(criteria.paymentMethodConfirmed())) {
            missing.add("결제 방식 확정");
        }

        if (criteria.isRepeatTrade()) {
            reasons.add("반복 거래 이력이 있어 거래 실적 기반 상담에 유리합니다.");
        } else if (Boolean.FALSE.equals(criteria.repeatTrade())) {
            missing.add("기존 거래 실적 또는 신규 거래 사유 확인");
        }

        if (criteria.isBuyerCreditStable()) {
            reasons.add("거래 상대방 신용 상태가 양호해 보험/매입 심사에 유리합니다.");
        } else if (Boolean.FALSE.equals(criteria.buyerCreditStable())) {
            missing.add("거래 상대방 신용 확인");
        }

        if (criteria.isCollateralAvailable()) {
            reasons.add("담보 또는 보증 제공이 가능해 대출성 상품 검토 여지가 높습니다.");
        } else if (Boolean.FALSE.equals(criteria.collateralAvailable())) {
            missing.add("담보 또는 보증 대체 조건 확인");
        }

        List<String> distinctMissing = missing.stream().distinct().toList();
        int readinessScore = readinessScore(criteria);
        if (distinctMissing.isEmpty()) {
            reasons.add("현재 입력 조건 기준으로 우선 상담 대상입니다.");
            return new EligibilityDecision(
                    "신청 가능성 높음",
                    reasons,
                    List.of(),
                    Math.max(90, readinessScore),
                    "필수 조건이 대부분 충족되어 상담/신청 준비 단계로 볼 수 있습니다."
            );
        }
        if (readinessScore >= 60) {
            return new EligibilityDecision(
                    "조건 추가 필요",
                    reasons,
                    distinctMissing,
                    readinessScore,
                    "보완 조건을 먼저 준비한 뒤 신청 가능성을 다시 확인하세요."
            );
        }
        if (readinessScore < 35) {
            return new EligibilityDecision(
                    "현재 부적합",
                    reasons,
                    distinctMissing,
                    readinessScore,
                    "필수 거래 증빙과 결제 조건을 먼저 확정한 뒤 상품 신청 가능성을 다시 확인하세요."
            );
        }
        return new EligibilityDecision(
                "현재 정보 부족",
                reasons,
                distinctMissing,
                readinessScore,
                "거래 증빙과 결제 조건을 먼저 확정해야 합니다."
        );
    }

    private static int readinessScore(ProductEligibilityCriteria criteria) {
        int score = 0;
        if (criteria.isContractReady()) {
            score += 25;
        }
        if (criteria.isSettlementDateConfirmed()) {
            score += 20;
        }
        if (criteria.isPaymentMethodConfirmed()) {
            score += 15;
        }
        if (criteria.isSme()) {
            score += 10;
        }
        if (criteria.isBuyerCreditStable()) {
            score += 10;
        }
        if (criteria.isLetterOfCreditReady()) {
            score += 10;
        }
        if (criteria.isRepeatTrade()) {
            score += 5;
        }
        if (criteria.isCollateralAvailable()) {
            score += 5;
        }
        return Math.min(100, score);
    }

    private static List<String> documentChecklist(TradeFinanceProduct product) {
        String name = product.getName();
        if (name.contains("수출환어음")) {
            return List.of("수출신용장 또는 수출계약서", "상업송장", "선하증권", "사업자등록증", "거래명세");
        }
        if (name.contains("환변동보험")) {
            return List.of("수출입계약서", "사업자등록증", "최근 환율 노출 금액 자료", "결제 예정일 자료");
        }
        if (name.contains("수입신용장")) {
            return List.of("수입계약서", "물품명세서", "담보 또는 보증 관련 자료", "사업자등록증");
        }
        if (name.contains("단기수출보험")) {
            return List.of("수출계약서", "수입자 정보", "결제조건 확인자료", "사업자등록증");
        }
        return List.of("사업자등록증", "수출입계약서", "매출 또는 재무자료", "결제 예정일 자료");
    }

    private record EligibilityDecision(
            String label,
            List<String> reasons,
            List<String> missingConditions,
            int readinessScore,
            String nextStep
    ) {
    }
}
