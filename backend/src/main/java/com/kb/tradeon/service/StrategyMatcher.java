package com.kb.tradeon.service;

import com.kb.tradeon.domain.TradeFinanceProduct;
import com.kb.tradeon.repository.TradeFinanceProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StrategyMatcher {

    private final TradeFinanceProductRepository productRepository;

    public StrategyMatcher(TradeFinanceProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<TradeFinanceProduct> matchProducts(String tradeType) {
        return productRepository.findByTradeTypeIn(List.of(tradeType, "both"));
    }

    public List<String> matchHedgeStrategy(VolatilityService.RiskGrade grade, long tradeAmount) {
        if (grade == VolatilityService.RiskGrade.HIGH) {
            return List.of("선물환 우선 검토", "환변동보험 동시 검토", "손실한도 기준 알림 설정");
        }
        if (grade == VolatilityService.RiskGrade.MEDIUM && tradeAmount > 100_000_000) {
            return List.of("선물환 일부 헤지", "환변동보험 보완", "결제일 전 주간 모니터링");
        }
        if (grade == VolatilityService.RiskGrade.MEDIUM) {
            return List.of("선물환 견적 확인", "목표환율/주의환율 설정");
        }
        return List.of("일일 환율 모니터링", "목표환율 도달 시 실행 준비");
    }
}
