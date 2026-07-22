package com.kb.tradeon.repository;

import com.kb.tradeon.domain.TradeFinanceProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TradeFinanceProductRepository extends JpaRepository<TradeFinanceProduct, Long> {
    List<TradeFinanceProduct> findByTradeTypeIn(List<String> tradeTypes);
}