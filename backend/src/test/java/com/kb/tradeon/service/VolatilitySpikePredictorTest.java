package com.kb.tradeon.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class VolatilitySpikePredictorTest {

    private final VolatilitySpikePredictor predictor = new VolatilitySpikePredictor();

    @Test
    void returnsBoundedSpikeProbability() {
        List<Double> rates = IntStream.range(0, 60)
                .mapToDouble(index -> 1480.0 + Math.sin(index / 3.0) * 8.0)
                .boxed()
                .toList();

        double probability = predictor.predictSpikeProbabilityPct(rates, 0.8);

        assertThat(probability).isBetween(0.0, 100.0);
    }

    @Test
    void returnsZeroWhenRateHistoryIsInsufficient() {
        double probability = predictor.predictSpikeProbabilityPct(List.of(1480.0), 0.8);

        assertThat(probability).isZero();
    }
}
