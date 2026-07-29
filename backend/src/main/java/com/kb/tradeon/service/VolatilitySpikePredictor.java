package com.kb.tradeon.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 향후 5일 내 환율 급등확률을 예측하는 모델.
 *
 * 학습 근거: USD/JPY/CNY 5년치 ECOS 실데이터(2021-01~2026-07, 풀링 3,984건, 급등 371건)로
 * sklearn LogisticRegression(class_weight=balanced) 1회 학습.
 * 5-fold 시계열 교차검증 평균 AUC-ROC 0.6222 (표준편차 0.0433).
 * 학습 스크립트: train_volatility_spike_model.py (팀 저장소 별도 보관)
 *
 * 주의: 아래 3개 피처는 학습 스크립트와 "완전히 동일한 정의"로 계산되어야
 * WEIGHTS가 의미를 가짐. VolatilityService의 퍼센트(%) 단위 계산과는
 * 단위가 다르므로(학습 시 소수 단위 사용) 이 클래스 안에서 직접 계산한다.
 */
@Service
public class VolatilitySpikePredictor {

    // sklearn LogisticRegression 학습 결과 (2026-07-30, USD/JPY/CNY 5년치 풀링 실데이터, class_weight=balanced)
    // sigmoid(WEIGHTS[0] + WEIGHTS[1]*x1 + WEIGHTS[2]*x2 + WEIGHTS[3]*x3)
    private static final double[] WEIGHTS = {
            -0.037673, -0.274456, -0.096407, 4.133670
    };

    private static final int RECENT_WINDOW = 5;   // x1, x2 계산에 쓰는 최근 일수
    private static final int VAR_LOOKBACK = 20;   // x3(VaR) 계산에 쓰는 과거 윈도우
    private static final int MIN_REQUIRED_RATES = VAR_LOOKBACK + 1; // 최소 필요 데이터 수

    /**
     * @param rates 오래된 날짜 -> 최신 날짜 순으로 정렬된 일별 환율 리스트.
     *              최소 {@value #MIN_REQUIRED_RATES}개 이상 필요 (부족하면 0.0 반환).
     * @return 0.0 ~ 100.0 사이의 급등확률(%)
     */
    public double predictSpikeProbabilityPct(List<Double> rates) {
        if (rates == null || rates.size() < MIN_REQUIRED_RATES) {
            return 0.0;
        }

        List<Double> dailyReturns = dailyReturns(rates);

        double recentAvgReturn = recentAvgReturn(dailyReturns);     // x1
        double trendDirection = trendDirection(rates);              // x2 (-1 / 0 / 1)
        double recentVar95 = recentVar95(dailyReturns);             // x3

        double score = WEIGHTS[0]
                + WEIGHTS[1] * recentAvgReturn
                + WEIGHTS[2] * trendDirection
                + WEIGHTS[3] * recentVar95;

        return round(sigmoid(score) * 100.0);
    }

    /** 일간 수익률(소수 단위, 예: 1.5% -> 0.015). 학습 스크립트의 pct_change()와 동일. */
    private List<Double> dailyReturns(List<Double> rates) {
        List<Double> returns = new ArrayList<>(rates.size() - 1);
        for (int i = 1; i < rates.size(); i++) {
            double previous = rates.get(i - 1);
            double current = rates.get(i);
            returns.add(previous == 0 ? 0.0 : (current - previous) / previous);
        }
        return returns;
    }

    /** x1: 최근 5일 평균 변동률 (부호 있는 소수, 절댓값 아님). */
    private double recentAvgReturn(List<Double> dailyReturns) {
        int size = dailyReturns.size();
        int start = Math.max(0, size - RECENT_WINDOW);
        List<Double> recent = dailyReturns.subList(start, size);
        return recent.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    /** x2: 추세방향 (5일 전 대비 상승=1, 하락=-1, 동일=0). */
    private double trendDirection(List<Double> rates) {
        int lastIndex = rates.size() - 1;
        int fiveDaysAgoIndex = Math.max(0, lastIndex - RECENT_WINDOW);
        double now = rates.get(lastIndex);
        double fiveDaysAgo = rates.get(fiveDaysAgoIndex);
        return Math.signum(now - fiveDaysAgo);
    }

    /** x3: 과거 20일 Historical VaR 95% (소수, 손실률을 양수로 표현). */
    private double recentVar95(List<Double> dailyReturns) {
        int size = dailyReturns.size();
        int start = Math.max(0, size - VAR_LOOKBACK);
        List<Double> window = new ArrayList<>(dailyReturns.subList(start, size));
        Collections.sort(window);

        // numpy.percentile(window, 5)와 동일한 방식(linear interpolation)으로 5th percentile 계산
        double percentile5 = percentile(window, 5.0);
        return -percentile5;
    }

    private double percentile(List<Double> sortedValues, double percentile) {
        if (sortedValues.isEmpty()) {
            return 0.0;
        }
        double rank = (percentile / 100.0) * (sortedValues.size() - 1);
        int lowerIndex = (int) Math.floor(rank);
        int upperIndex = (int) Math.ceil(rank);
        if (lowerIndex == upperIndex) {
            return sortedValues.get(lowerIndex);
        }
        double weight = rank - lowerIndex;
        return sortedValues.get(lowerIndex) * (1 - weight) + sortedValues.get(upperIndex) * weight;
    }

    private double sigmoid(double value) {
        return 1.0 / (1.0 + Math.exp(-value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}