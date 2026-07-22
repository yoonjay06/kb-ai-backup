package com.kb.tradeon.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Component
public class EcosClient {
    private final WebClient webClient;
    private final String apiKey;
    private final String statCode;
    private final String usdItemCode;

    public EcosClient(
            WebClient.Builder builder,
            @Value("${ecos.api-key}") String apiKey,
            @Value("${ecos.usd-stat-code}") String statCode,
            @Value("${ecos.usd-item-code}") String usdItemCode
    ) {
        this.webClient = builder.baseUrl("https://ecos.bok.or.kr").build();
        this.apiKey = apiKey;
        this.statCode = statCode;
        this.usdItemCode = usdItemCode;
    }

    /**
     * 최근 N일간의 원/달러 일별 환율 데이터를 조회한다.
     * 반환값: 오래된 날짜 -> 최신 날짜 순으로 정렬된 환율 리스트
     *
     * 실제 검증된 통계표코드: 731Y001 (3.1.1.1. 주요국 통화의 대원화환율, 일별)
     * 실제 검증된 USD 항목코드: 0000001 (원/미국달러(매매기준율))
     */
    public List<Double> fetchRecentDailyRates(int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays((long) (days * 1.6) + 10); // 주말/공휴일 감안해 여유있게 조회

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd");

        String uri = String.format(
                "/api/StatisticSearch/%s/json/kr/1/100/%s/D/%s/%s/%s",
                apiKey, statCode, startDate.format(fmt), endDate.format(fmt), usdItemCode
        );

        Map response = webClient.get()
                .uri(uri)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        return parseRates(response, days);
    }

    @SuppressWarnings("unchecked")
    private List<Double> parseRates(Map<String, Object> response, int days) {
        Map<String, Object> statisticSearch = (Map<String, Object>) response.get("StatisticSearch");
        if (statisticSearch == null) {
            throw new IllegalStateException("ECOS 응답 형식이 예상과 다릅니다: " + response);
        }

        Object rowObj = statisticSearch.get("row");
        if (!(rowObj instanceof List)) {
            throw new IllegalStateException("ECOS 응답에 조회된 데이터가 없습니다: " + response);
        }
        List<Map<String, String>> items = (List<Map<String, String>>) rowObj;

        return items.stream()
                .map(item -> Double.parseDouble(item.get("DATA_VALUE")))
                .skip(Math.max(0, items.size() - days))
                .toList();
    }
    
}