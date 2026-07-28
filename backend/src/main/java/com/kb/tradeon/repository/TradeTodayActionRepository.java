package com.kb.tradeon.repository;

import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.TradeTodayActionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TradeTodayActionRepository extends JpaRepository<TradeTodayActionItem, Long> {

    List<TradeTodayActionItem> findByTradeAndActionDateOrderById(ManagedTrade trade, LocalDate actionDate);

    Optional<TradeTodayActionItem> findByTradeAndActionDateAndActionText(
            ManagedTrade trade,
            LocalDate actionDate,
            String actionText
    );

    Optional<TradeTodayActionItem> findByIdAndTrade(Long id, ManagedTrade trade);

    void deleteByTrade(ManagedTrade trade);
}
