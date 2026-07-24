package com.kb.tradeon.repository;

import com.kb.tradeon.domain.ManagedTrade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ManagedTradeRepository extends JpaRepository<ManagedTrade, Long> {
    List<ManagedTrade> findTop20ByOrderByCreatedAtDesc();
}
