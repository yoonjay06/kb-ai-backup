package com.kb.tradeon.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ManagedTradeRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsUnsupportedCurrency() {
        ManagedTradeRequest request = new ManagedTradeRequest(
                "export",
                "US",
                "EUR",
                100000L,
                LocalDate.now().plusMonths(1),
                1480.0,
                1450.0,
                3000000L,
                true,
                true,
                false,
                true,
                true,
                true,
                false,
                true,
                false
        );

        assertThat(validator.validate(request))
                .extracting(error -> error.getPropertyPath().toString())
                .contains("currency");
    }

    @Test
    void acceptsSupportedCurrency() {
        ManagedTradeRequest request = new ManagedTradeRequest(
                "import",
                "JP",
                "JPY",
                8000000L,
                LocalDate.now().plusMonths(1),
                9.8,
                10.1,
                3000000L,
                true,
                true,
                false,
                true,
                true,
                true,
                false,
                true,
                false
        );

        assertThat(validator.validate(request)).isEmpty();
    }
}
