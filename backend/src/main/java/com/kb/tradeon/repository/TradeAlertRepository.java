package com.kb.tradeon.repository;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.TradeAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TradeAlertRepository extends JpaRepository<TradeAlert, Long> {
    List<TradeAlert> findTop30ByUserOrderByCreatedAtDesc(AppUser user);

    Optional<TradeAlert> findByIdAndUser(Long id, AppUser user);

    void deleteByTrade(ManagedTrade trade);

    boolean existsByTradeAndAlertTypeAndCreatedAtBetween(
            ManagedTrade trade,
            String alertType,
            LocalDateTime start,
            LocalDateTime end
    );
}
