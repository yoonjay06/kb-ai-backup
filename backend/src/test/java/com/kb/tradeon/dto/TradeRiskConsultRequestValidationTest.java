package com.kb.tradeon.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TradeRiskConsultRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validatesTradeRiskConsultRequest() {
        TradeRiskConsultRequest request = new TradeRiskConsultRequest("domestic", 0L, "EUR", null, -1L, null, null, null, null, null, null, null, null);

        assertThat(validator.validate(request))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("tradeType", "tradeAmount", "currency", "lossLimitKrw");
    }

    @Test
    void acceptsValidTradeRiskConsultRequest() {
        TradeRiskConsultRequest request = new TradeRiskConsultRequest("export", 100000L, "JPY", null, null, null, null, null, null, null, null, null, null);

        assertThat(validator.validate(request)).isEmpty();
    }
}
