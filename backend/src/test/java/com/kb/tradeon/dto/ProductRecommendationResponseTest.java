package com.kb.tradeon.dto;

import com.kb.tradeon.domain.TradeFinanceProduct;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRecommendationResponseTest {

    @Test
    void marksProductReadyWhenRequiredConditionsArePresent() {
        TradeFinanceProduct product = new TradeFinanceProduct(
                "환변동보험",
                "both",
                "수출입 계약과 외화 결제 예정 금액이 있는 기업 대상",
                "환율 변동 손실을 보험으로 보전하는 상품"
        );
        ProductEligibilityCriteria criteria = ProductEligibilityCriteria.from(
                true,
                false,
                true,
                true,
                LocalDate.now().plusMonths(2)
        );

        ProductRecommendationResponse response = ProductRecommendationResponse.from(product, criteria);

        assertThat(response.applicationLikelihood()).isEqualTo("신청 가능성 높음");
        assertThat(response.missingConditions()).isEmpty();
        assertThat(response.eligibilityReasons()).anyMatch(reason -> reason.contains("중소기업"));
    }

    @Test
    void exposesMissingConditionsWhenRequiredInformationIsAbsent() {
        TradeFinanceProduct product = new TradeFinanceProduct(
                "수출환어음매입",
                "export",
                "수출신용장 또는 수출계약서 보유 시 이용 가능",
                "수출대금을 결제일 이전에 미리 현금화하는 상품"
        );
        ProductEligibilityCriteria criteria = ProductEligibilityCriteria.from(
                false,
                false,
                false,
                true,
                LocalDate.now().plusMonths(2)
        );

        ProductRecommendationResponse response = ProductRecommendationResponse.from(product, criteria);

        assertThat(response.applicationLikelihood()).isEqualTo("현재 정보 부족");
        assertThat(response.missingConditions())
                .contains("수출입계약서", "수출신용장 또는 수출계약서", "대금 수령 예정일 확정");
    }
}
