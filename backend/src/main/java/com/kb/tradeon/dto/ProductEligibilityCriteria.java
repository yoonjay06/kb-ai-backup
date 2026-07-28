package com.kb.tradeon.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Schema(description = "상품 신청 가능성 판단에 사용하는 거래 조건")
public record ProductEligibilityCriteria(
        @Schema(description = "계약서 보유 여부", example = "true")
        Boolean hasContract,

        @Schema(description = "신용장 보유 여부", example = "false")
        Boolean hasLetterOfCredit,

        @Schema(description = "결제 예정일 확정 여부", example = "true")
        Boolean settlementDateConfirmed,

        @Schema(description = "중소기업 여부", example = "true")
        Boolean sme,

        @Schema(description = "결제 예정일까지 남은 일수", example = "68")
        Integer daysUntilSettlement,

        @Schema(description = "결제 방식 확정 여부", example = "true")
        Boolean paymentMethodConfirmed,

        @Schema(description = "반복 거래 여부", example = "true")
        Boolean repeatTrade,

        @Schema(description = "거래 상대방 신용 상태 양호 여부", example = "true")
        Boolean buyerCreditStable,

        @Schema(description = "담보 또는 보증 제공 가능 여부", example = "false")
        Boolean collateralAvailable
) {
    public boolean isContractReady() {
        return Boolean.TRUE.equals(hasContract);
    }

    public boolean isLetterOfCreditReady() {
        return Boolean.TRUE.equals(hasLetterOfCredit);
    }

    public boolean isSettlementDateConfirmed() {
        return Boolean.TRUE.equals(settlementDateConfirmed);
    }

    public boolean isSme() {
        return Boolean.TRUE.equals(sme);
    }

    public int daysUntilSettlementOrDefault() {
        return daysUntilSettlement == null ? 90 : daysUntilSettlement;
    }

    public boolean isPaymentMethodConfirmed() {
        return Boolean.TRUE.equals(paymentMethodConfirmed);
    }

    public boolean isRepeatTrade() {
        return Boolean.TRUE.equals(repeatTrade);
    }

    public boolean isBuyerCreditStable() {
        return Boolean.TRUE.equals(buyerCreditStable);
    }

    public boolean isCollateralAvailable() {
        return Boolean.TRUE.equals(collateralAvailable);
    }

    public static ProductEligibilityCriteria from(
            Boolean hasContract,
            Boolean hasLetterOfCredit,
            Boolean settlementDateConfirmed,
            Boolean sme,
            LocalDate settlementDate,
            Boolean paymentMethodConfirmed,
            Boolean repeatTrade,
            Boolean buyerCreditStable,
            Boolean collateralAvailable
    ) {
        Integer days = settlementDate == null ? null : Math.toIntExact(ChronoUnit.DAYS.between(LocalDate.now(), settlementDate));
        return new ProductEligibilityCriteria(
                hasContract,
                hasLetterOfCredit,
                settlementDateConfirmed,
                sme,
                days,
                paymentMethodConfirmed,
                repeatTrade,
                buyerCreditStable,
                collateralAvailable
        );
    }

    public static ProductEligibilityCriteria defaultCriteria() {
        return new ProductEligibilityCriteria(null, null, null, null, null, null, null, null, null);
    }
}
