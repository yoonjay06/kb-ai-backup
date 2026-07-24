package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeFinanceProduct;
import io.swagger.v3.oas.annotations.media.Schema;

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

        @Schema(description = "신청 가능성", example = "조건 확인 필요")
        String applicationLikelihood,

        @Schema(description = "필요 서류 체크리스트")
        List<String> documentChecklist
) {
    public static ProductRecommendationResponse from(TradeFinanceProduct product) {
        return new ProductRecommendationResponse(
                product.getId(),
                product.getName(),
                product.getTradeType(),
                product.getEligibilityNote(),
                product.getDescription(),
                applicationLikelihood(product),
                documentChecklist(product)
        );
    }

    private static String applicationLikelihood(TradeFinanceProduct product) {
        String name = product.getName();
        if (name.contains("환변동보험") || name.contains("무역금융대출")) {
            return "신청 가능성 높음";
        }
        if (name.contains("수출환어음") || name.contains("단기수출보험")) {
            return "서류 확인 필요";
        }
        return "거래 조건 확인 필요";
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
}
