package com.kb.tradeon.repository;

import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.ManagedTradeHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ManagedTradeHistoryRepository extends JpaRepository<ManagedTradeHistory, Long> {
    Optional<ManagedTradeHistory> findByTradeAndSnapshotDate(ManagedTrade trade, LocalDate snapshotDate);

    List<ManagedTradeHistory> findTop30ByTradeOrderBySnapshotDateDesc(ManagedTrade trade);

    List<ManagedTradeHistory> findByTradeAndSnapshotDateBetweenOrderBySnapshotDate(
            ManagedTrade trade,
            LocalDate startDate,
            LocalDate endDate
    );

    Optional<ManagedTradeHistory> findFirstByTradeAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
            ManagedTrade trade,
            LocalDate snapshotDate
    );

    void deleteByTrade(ManagedTrade trade);
}
