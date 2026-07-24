package com.kb.tradeon.client;

import com.kb.tradeon.domain.ExchangeRateCache;
import com.kb.tradeon.repository.ExchangeRateCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class EcosClient {
    private static final Logger log = LoggerFactory.getLogger(EcosClient.class);

    private final WebClient webClient;
    private final ExchangeRateCacheRepository exchangeRateCacheRepository;
    private final String apiKey;
    private final String statCode;
    private final String usdItemCode;

    public EcosClient(
            WebClient.Builder builder,
            ExchangeRateCacheRepository exchangeRateCacheRepository,
            @Value("${ecos.api-key}") String apiKey,
            @Value("${ecos.usd-stat-code}") String statCode,
            @Value("${ecos.usd-item-code}") String usdItemCode
    ) {
        this.webClient = builder.baseUrl("https://ecos.bok.or.kr").build();
        this.exchangeRateCacheRepository = exchangeRateCacheRepository;
        this.apiKey = apiKey;
        this.statCode = statCode;
        this.usdItemCode = usdItemCode;
    }

    public List<Double> fetchRecentDailyRates(int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays((long) (days * 1.6) + 10);

        List<ExchangeRateCache> cachedRates = findCachedRates(startDate, endDate);
        if (hasEnoughRecentCache(cachedRates, days, endDate)) {
            log.info("exchange rate cache hit. days={}, cachedRates={}", days, cachedRates.size());
            return toRecentRates(cachedRates, days);
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("ECOS API key is blank and cache is insufficient. using demo exchange rates. days={}", days);
            return demoRates(days);
        }

        log.info("exchange rate cache miss. days={}, cachedRates={}, startDate={}, endDate={}", days, cachedRates.size(), startDate, endDate);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd");

        String uri = String.format(
                "/api/StatisticSearch/%s/json/kr/1/100/%s/D/%s/%s/%s",
                apiKey, statCode, startDate.format(fmt), endDate.format(fmt), usdItemCode
        );

        Map response;
        try {
            response = webClient.get()
                    .uri(uri)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
        } catch (Exception e) {
            if (cachedRates.size() >= days) {
                log.warn("ECOS API call failed. falling back to existing cache. days={}, cachedRates={}", days, cachedRates.size(), e);
                return toRecentRates(cachedRates, days);
            }
            log.warn("ECOS API call failed and cache is insufficient. using demo exchange rates. days={}", days, e);
            return demoRates(days);
        }

        List<ExchangeRateCache> fetchedRates;
        try {
            fetchedRates = parseRates(response);
            saveNewRates(fetchedRates);
        } catch (RuntimeException e) {
            if (cachedRates.size() >= days) {
                log.warn("ECOS response parsing failed. falling back to existing cache. days={}, cachedRates={}", days, cachedRates.size(), e);
                return toRecentRates(cachedRates, days);
            }
            log.warn("ECOS response parsing failed and cache is insufficient. using demo exchange rates. days={}", days, e);
            return demoRates(days);
        }

        List<ExchangeRateCache> refreshedRates = findCachedRates(startDate, endDate);
        return toRecentRates(refreshedRates, days);
    }

    @SuppressWarnings("unchecked")
    private List<ExchangeRateCache> parseRates(Map<String, Object> response) {
        Map<String, Object> statisticSearch = (Map<String, Object>) response.get("StatisticSearch");
        if (statisticSearch == null) {
            throw new IllegalStateException("ECOS 응답 형식이 예상과 다릅니다: " + response);
        }

        Object rowObj = statisticSearch.get("row");
        if (!(rowObj instanceof List)) {
            throw new IllegalStateException("ECOS 응답에 조회 데이터가 없습니다: " + response);
        }
        List<Map<String, String>> items = (List<Map<String, String>>) rowObj;

        return items.stream()
                .map(item -> new ExchangeRateCache(
                        statCode,
                        usdItemCode,
                        LocalDate.parse(item.get("TIME"), DateTimeFormatter.BASIC_ISO_DATE),
                        Double.parseDouble(item.get("DATA_VALUE"))
                ))
                .toList();
    }

    private List<ExchangeRateCache> findCachedRates(LocalDate startDate, LocalDate endDate) {
        return exchangeRateCacheRepository.findByStatCodeAndItemCodeAndRateDateBetweenOrderByRateDateAsc(
                statCode,
                usdItemCode,
                startDate,
                endDate
        );
    }

    private boolean hasEnoughRecentCache(List<ExchangeRateCache> cachedRates, int days, LocalDate today) {
        if (cachedRates.size() < days) {
            return false;
        }

        LocalDate latestCachedDate = cachedRates.get(cachedRates.size() - 1).getRateDate();
        return !latestCachedDate.isBefore(today.minusDays(3));
    }

    private List<Double> toRecentRates(List<ExchangeRateCache> cachedRates, int days) {
        if (cachedRates.size() < days) {
            throw new IllegalStateException("환율 캐시에 필요한 데이터가 부족합니다. cached=" + cachedRates.size() + ", required=" + days);
        }

        return cachedRates.stream()
                .skip(Math.max(0, cachedRates.size() - days))
                .map(ExchangeRateCache::getRate)
                .toList();
    }

    private void saveNewRates(List<ExchangeRateCache> fetchedRates) {
        Set<LocalDate> fetchedDates = fetchedRates.stream()
                .map(ExchangeRateCache::getRateDate)
                .collect(java.util.stream.Collectors.toSet());
        Set<LocalDate> cachedDates = new HashSet<>(
                exchangeRateCacheRepository.findByStatCodeAndItemCodeAndRateDateIn(statCode, usdItemCode, fetchedDates)
                        .stream()
                        .map(ExchangeRateCache::getRateDate)
                        .toList()
        );

        List<ExchangeRateCache> newRates = fetchedRates.stream()
                .filter(rate -> !cachedDates.contains(rate.getRateDate()))
                .toList();

        exchangeRateCacheRepository.saveAll(newRates);
        log.info("exchange rate cache saved. fetchedRates={}, newRates={}", fetchedRates.size(), newRates.size());
    }

    private List<Double> demoRates(int days) {
        return java.util.stream.IntStream.range(0, days)
                .mapToDouble(i -> 1470.0 + Math.sin(i / 4.0) * 12.0 + (i % 7) * 0.7)
                .boxed()
                .toList();
    }
}
