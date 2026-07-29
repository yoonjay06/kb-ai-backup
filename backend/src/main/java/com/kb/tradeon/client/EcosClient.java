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
    private final String jpyItemCode;
    private final String cnyItemCode;

    public EcosClient(
            WebClient.Builder builder,
            ExchangeRateCacheRepository exchangeRateCacheRepository,
            @Value("${ecos.api-key}") String apiKey,
            @Value("${ecos.usd-stat-code}") String statCode,
            @Value("${ecos.usd-item-code}") String usdItemCode,
            @Value("${ecos.jpy-item-code:0000002}") String jpyItemCode,
            @Value("${ecos.cny-item-code:0000053}") String cnyItemCode
    ) {
        this.webClient = builder
                .baseUrl("https://ecos.bok.or.kr")
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024)) // 10MB로 상향
                .build();
        this.exchangeRateCacheRepository = exchangeRateCacheRepository;
        this.apiKey = apiKey;
        this.statCode = statCode;
        this.usdItemCode = usdItemCode;
        this.jpyItemCode = jpyItemCode;
        this.cnyItemCode = cnyItemCode;
    }

    public List<Double> fetchRecentDailyRates(int days) {
        return fetchRecentDailyRates("USD", days);
    }

    public List<Double> fetchRecentDailyRates(String currency, int days) {
        CurrencyRateSpec rateSpec = rateSpec(currency);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays((long) (days * 1.6) + 10);

        List<ExchangeRateCache> cachedRates = findCachedRates(rateSpec.itemCode(), startDate, endDate);
        if (hasEnoughRecentCache(cachedRates, days, endDate)) {
            log.info("exchange rate cache hit. currency={}, days={}, cachedRates={}", rateSpec.currency(), days, cachedRates.size());
            return toRecentRates(cachedRates, days, rateSpec);
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("ECOS API key is blank and cache is insufficient. using demo exchange rates. currency={}, days={}", rateSpec.currency(), days);
            return demoRates(rateSpec.currency(), days);
        }

        log.info("exchange rate cache miss. currency={}, days={}, cachedRates={}, startDate={}, endDate={}",
                rateSpec.currency(), days, cachedRates.size(), startDate, endDate);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd");

        int rowCount = Math.max(100, (int) (days * 1.6) + 20);
        String uri = String.format(
        "/api/StatisticSearch/%s/json/kr/1/%d/%s/D/%s/%s/%s",
                apiKey, rowCount, statCode, startDate.format(fmt), endDate.format(fmt), rateSpec.itemCode()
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
                log.warn("ECOS API call failed. falling back to existing cache. currency={}, days={}, cachedRates={}",
                        rateSpec.currency(), days, cachedRates.size(), e);
                return toRecentRates(cachedRates, days, rateSpec);
            }
            log.warn("ECOS API call failed and cache is insufficient. using demo exchange rates. currency={}, days={}",
                    rateSpec.currency(), days, e);
            return demoRates(rateSpec.currency(), days);
        }

        List<ExchangeRateCache> fetchedRates;
        try {
            fetchedRates = parseRates(response, rateSpec.itemCode());
            saveNewRates(fetchedRates, rateSpec.itemCode());
        } catch (RuntimeException e) {
            if (cachedRates.size() >= days) {
                log.warn("ECOS response parsing failed. falling back to existing cache. currency={}, days={}, cachedRates={}",
                        rateSpec.currency(), days, cachedRates.size(), e);
                return toRecentRates(cachedRates, days, rateSpec);
            }
            log.warn("ECOS response parsing failed and cache is insufficient. using demo exchange rates. currency={}, days={}",
                    rateSpec.currency(), days, e);
            return demoRates(rateSpec.currency(), days);
        }

        List<ExchangeRateCache> refreshedRates = findCachedRates(rateSpec.itemCode(), startDate, endDate);
        return toRecentRates(refreshedRates, days, rateSpec);
    }

    @SuppressWarnings("unchecked")
    private List<ExchangeRateCache> parseRates(Map<String, Object> response, String itemCode) {
        Map<String, Object> statisticSearch = (Map<String, Object>) response.get("StatisticSearch");
        if (statisticSearch == null) {
            throw new IllegalStateException("Unexpected ECOS response: " + response);
        }

        Object rowObj = statisticSearch.get("row");
        if (!(rowObj instanceof List)) {
            throw new IllegalStateException("ECOS response has no rows: " + response);
        }
        List<Map<String, String>> items = (List<Map<String, String>>) rowObj;

        return items.stream()
                .map(item -> new ExchangeRateCache(
                        statCode,
                        itemCode,
                        LocalDate.parse(item.get("TIME"), DateTimeFormatter.BASIC_ISO_DATE),
                        Double.parseDouble(item.get("DATA_VALUE"))
                ))
                .toList();
    }

    private List<ExchangeRateCache> findCachedRates(String itemCode, LocalDate startDate, LocalDate endDate) {
        return exchangeRateCacheRepository.findByStatCodeAndItemCodeAndRateDateBetweenOrderByRateDateAsc(
                statCode,
                itemCode,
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

    private List<Double> toRecentRates(List<ExchangeRateCache> cachedRates, int days, CurrencyRateSpec rateSpec) {
        if (cachedRates.size() < days) {
            throw new IllegalStateException("Insufficient exchange rate cache. cached=" + cachedRates.size() + ", required=" + days);
        }

        return cachedRates.stream()
                .skip(Math.max(0, cachedRates.size() - days))
                .map(rate -> normalizeRate(rate.getRate(), rateSpec))
                .toList();
    }

    private void saveNewRates(List<ExchangeRateCache> fetchedRates, String itemCode) {
        Set<LocalDate> fetchedDates = fetchedRates.stream()
                .map(ExchangeRateCache::getRateDate)
                .collect(java.util.stream.Collectors.toSet());
        Set<LocalDate> cachedDates = new HashSet<>(
                exchangeRateCacheRepository.findByStatCodeAndItemCodeAndRateDateIn(statCode, itemCode, fetchedDates)
                        .stream()
                        .map(ExchangeRateCache::getRateDate)
                        .toList()
        );

        List<ExchangeRateCache> newRates = fetchedRates.stream()
                .filter(rate -> !cachedDates.contains(rate.getRateDate()))
                .toList();

        exchangeRateCacheRepository.saveAll(newRates);
        log.info("exchange rate cache saved. itemCode={}, fetchedRates={}, newRates={}", itemCode, fetchedRates.size(), newRates.size());
    }

    private CurrencyRateSpec rateSpec(String currency) {
        String normalizedCurrency = currency == null ? "USD" : currency.toUpperCase();
        return switch (normalizedCurrency) {
            case "JPY" -> new CurrencyRateSpec("JPY", jpyItemCode, 100.0);
            case "CNY" -> new CurrencyRateSpec("CNY", cnyItemCode, 1.0);
            default -> new CurrencyRateSpec("USD", usdItemCode, 1.0);
        };
    }

    private double normalizeRate(double rate, CurrencyRateSpec rateSpec) {
        return Math.round((rate / rateSpec.unitDivisor()) * 100.0) / 100.0;
    }

    private List<Double> demoRates(String currency, int days) {
        double baseRate = switch (currency) {
            case "JPY" -> 9.8;
            case "CNY" -> 205.0;
            default -> 1470.0;
        };
        double swing = switch (currency) {
            case "JPY" -> 0.08;
            case "CNY" -> 1.8;
            default -> 12.0;
        };
        double drift = switch (currency) {
            case "JPY" -> 0.01;
            case "CNY" -> 0.12;
            default -> 0.7;
        };

        return java.util.stream.IntStream.range(0, days)
                .mapToDouble(i -> baseRate + Math.sin(i / 4.0) * swing + (i % 7) * drift)
                .boxed()
                .toList();
    }

    private record CurrencyRateSpec(String currency, String itemCode, double unitDivisor) {
    }
}
