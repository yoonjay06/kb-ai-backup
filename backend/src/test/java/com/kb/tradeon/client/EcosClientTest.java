package com.kb.tradeon.client;

import com.kb.tradeon.repository.ExchangeRateCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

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
                "0000001"
        );

        List<Double> rates = client.fetchRecentDailyRates(14);

        assertThat(rates).hasSize(14);
        assertThat(rates).allMatch(rate -> rate > 1400.0);
        verify(repository, never()).saveAll(any());
    }
}
