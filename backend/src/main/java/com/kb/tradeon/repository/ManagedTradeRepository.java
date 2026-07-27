package com.kb.tradeon.repository;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ManagedTradeRepository extends JpaRepository<ManagedTrade, Long> {
    List<ManagedTrade> findTop20ByUserOrderByCreatedAtDesc(AppUser user);

    List<ManagedTrade> findByUserOrderByCreatedAtDesc(AppUser user);

    List<ManagedTrade> findAllByOrderByCreatedAtDesc();

    Optional<ManagedTrade> findByIdAndUser(Long id, AppUser user);
}
