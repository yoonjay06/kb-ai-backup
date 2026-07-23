package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeFinanceProduct;
import io.swagger.v3.oas.annotations.media.Schema;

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
        String description
) {
    public static ProductRecommendationResponse from(TradeFinanceProduct product) {
        return new ProductRecommendationResponse(
                product.getId(),
                product.getName(),
                product.getTradeType(),
                product.getEligibilityNote(),
                product.getDescription()
        );
    }
}
