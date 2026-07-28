package com.kb.tradeon.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class VolatilityServiceTest {

    private final VolatilityService volatilityService = new VolatilityService();

    @Test
    void calculatesHistoricalVarCvarFromAdverseExportReturns() {
        List<Double> rates = List.of(
                1500.0, 1498.0, 1502.0, 1488.0, 1491.0,
                1475.0, 1479.0, 1462.0, 1468.0, 1455.0
        );

        VolatilityService.VarCvarMetrics metrics = volatilityService.calculateHistoricalVarCvar(
                rates,
                "export",
                100000L,
                1455.0,
                30
        );

        assertThat(metrics.confidenceLevelPct()).isEqualTo(95);
        assertThat(metrics.horizonDays()).isEqualTo(30);
        assertThat(metrics.horizonTradingDays()).isEqualTo(21);
        assertThat(metrics.dailyVarPct()).isPositive();
        assertThat(metrics.dailyCvarPct()).isGreaterThanOrEqualTo(metrics.dailyVarPct());
        assertThat(metrics.varKrw()).isPositive();
        assertThat(metrics.cvarKrw()).isGreaterThanOrEqualTo(metrics.varKrw());
    }

    @Test
    void returnsZeroMetricsWhenRatesAreInsufficient() {
        VolatilityService.VarCvarMetrics metrics = volatilityService.calculateHistoricalVarCvar(
                List.of(1480.0),
                "import",
                100000L,
                1480.0,
                30
        );

        assertThat(metrics.varKrw()).isZero();
        assertThat(metrics.cvarKrw()).isZero();
    }
}
