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

        double probability = predictor.predictSpikeProbabilityPct(rates);

        assertThat(probability).isBetween(0.0, 100.0);
    }

    @Test
    void returnsZeroWhenRateHistoryIsInsufficient() {
        // VaR 계산에 필요한 최소 데이터(과거 20일 + 1) 미만이면 0.0 반환
        List<Double> tooFewRates = IntStream.range(0, 10)
                .mapToDouble(index -> 1480.0 + index)
                .boxed()
                .toList();

        double probability = predictor.predictSpikeProbabilityPct(tooFewRates);

        assertThat(probability).isZero();
    }

    @Test
    void higherRecentVolatilityLeadsToHigherOrEqualSpikeProbability() {
        // 최근 변동성이 훨씬 큰 시나리오가, 안정적인 시나리오보다 급등확률이 낮지는 않아야 함
        List<Double> stableRates = IntStream.range(0, 30)
                .mapToDouble(index -> 1480.0 + Math.sin(index / 5.0) * 1.0)
                .boxed()
                .toList();
        List<Double> volatileRates = IntStream.range(0, 30)
                .mapToDouble(index -> 1480.0 + Math.sin(index / 1.5) * 30.0)
                .boxed()
                .toList();

        double stableProbability = predictor.predictSpikeProbabilityPct(stableRates);
        double volatileProbability = predictor.predictSpikeProbabilityPct(volatileRates);

        assertThat(volatileProbability).isGreaterThanOrEqualTo(stableProbability);
    }
}