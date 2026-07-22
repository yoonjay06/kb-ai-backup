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

    /**
     * 거래유형(export/import)에 맞는 무역금융 상품을 조회한다.
     * "both"로 등록된 상품(환변동보험 등)은 수출/수입 관계없이 항상 포함.
     */
    public List<TradeFinanceProduct> matchProducts(String tradeType) {
        return productRepository.findByTradeTypeIn(List.of(tradeType, "both"));
    }

    /**
     * 리스크 등급에 따른 헤지 전략 추천 (기존 설계 그대로)
     */
    public List<String> matchHedgeStrategy(VolatilityService.RiskGrade grade, long tradeAmount) {
        if (grade == VolatilityService.RiskGrade.HIGH) {
            return List.of("선물환 계약 강력 권장");
        } else if (grade == VolatilityService.RiskGrade.MEDIUM && tradeAmount > 100_000_000) {
            return List.of("선물환 + 통화옵션 병행 검토");
        } else if (grade == VolatilityService.RiskGrade.MEDIUM) {
            return List.of("선물환 계약 검토");
        } else {
            return List.of("헤지 불필요 (자연 노출 감수 가능)");
        }
    }
}