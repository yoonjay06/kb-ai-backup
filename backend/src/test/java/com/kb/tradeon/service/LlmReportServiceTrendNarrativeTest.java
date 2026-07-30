package com.kb.tradeon.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LlmReportServiceTrendNarrativeTest {

    private final LlmReportService service = new LlmReportService(
            null, null, null, null, null, null, null
    );

    @Test
    void returnsInsufficientDataMessageWhenTooFewRates() {
        String narrative = service.buildTrendNarrative(List.of(1480.0, 1481.0));

        assertThat(narrative).isEqualTo("환율 데이터가 충분하지 않아 추세를 판단할 수 없습니다.");
    }

    @Test
    void describesDownwardPositionRelativeToHigh() {
        List<Double> rates = List.of(
                1513.5, 1512.8, 1523.4, 1535.0, 1535.7, 1537.2, 1538.3, 1545.3, 1544.2, 1541.5,
                1548.4, 1554.4, 1554.1, 1539.7, 1531.8, 1526.6, 1509.9, 1504.2, 1507.1, 1504.9,
                1492.2, 1488.8, 1484.3, 1482.0, 1475.6, 1480.9, 1469.4, 1466.3, 1465.4, 1466.2
        );

        String narrative = service.buildTrendNarrative(rates);

        assertThat(narrative).contains("고점 1554.40 대비 -5.7% 위치");
        assertThat(narrative).contains("변동성은 최근 10일 기준");
    }

    @Test
    void detectsConsecutiveUpwardStreak() {
        List<Double> rates = List.of(
                1400.0, 1401.0, 1402.0, 1403.0, 1404.0, 1405.0,
                1406.0, 1407.0, 1408.0, 1409.0, 1410.0, 1411.0
        );

        String narrative = service.buildTrendNarrative(rates);

        assertThat(narrative).contains("연속 상승");
    }

    @Test
    void narrativeEndsWithSingleTrailingPeriod() {
        List<Double> rates = List.of(
                1400.0, 1401.0, 1402.0, 1403.0, 1404.0, 1405.0,
                1406.0, 1407.0, 1408.0, 1409.0, 1410.0, 1411.0
        );

        String narrative = service.buildTrendNarrative(rates);

        assertThat(narrative).endsWith(".");
        assertThat(narrative).doesNotContain("..");
    }
}