package com.kb.tradeon.client;

import com.kb.tradeon.repository.ExchangeRateCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EcosClientTest {

    private final ExchangeRateCacheRepository repository = mock(ExchangeRateCacheRepository.class);

    @Test
    void returnsDemoRatesWhenApiKeyIsBlankAndCacheIsInsufficient() {
        when(repository.findByStatCodeAndItemCodeAndRateDateBetweenOrderByRateDateAsc(
                eq("731Y001"),
                eq("0000001"),
                any(),
                any()
        )).thenReturn(List.of());

        EcosClient client = new EcosClient(
                WebClient.builder(),
                repository,
                "",
                "731Y001",
                "0000001",
                "0000002",
                "0000053"
        );

        List<Double> rates = client.fetchRecentDailyRates(14);

        assertThat(rates).hasSize(14);
        assertThat(rates).allMatch(rate -> rate > 1400.0);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void normalizesJpyRatesFromHundredYenUnitToSingleYenUnit() {
        LocalDate today = LocalDate.now();
        when(repository.findByStatCodeAndItemCodeAndRateDateBetweenOrderByRateDateAsc(
                eq("731Y001"),
                eq("0000002"),
                any(),
                any()
        )).thenReturn(java.util.stream.IntStream.range(0, 14)
                .mapToObj(i -> new com.kb.tradeon.domain.ExchangeRateCache("731Y001", "0000002", today.minusDays(13 - i), 980.0 + i))
                .toList());

        EcosClient client = new EcosClient(
                WebClient.builder(),
                repository,
                "",
                "731Y001",
                "0000001",
                "0000002",
                "0000053"
        );

        List<Double> rates = client.fetchRecentDailyRates("JPY", 14);

        assertThat(rates).hasSize(14);
        assertThat(rates.get(0)).isEqualTo(9.8);
        assertThat(rates.get(13)).isEqualTo(9.93);
    }
}
