package com.kb.tradeon.repository;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.ManagedTrade;
import com.kb.tradeon.domain.TradeDocumentChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TradeDocumentChecklistRepository extends JpaRepository<TradeDocumentChecklistItem, Long> {

    List<TradeDocumentChecklistItem> findByUserAndTradeAndProductKeyOrderByDocumentName(
            AppUser user,
            ManagedTrade trade,
            String productKey
    );

    Optional<TradeDocumentChecklistItem> findByUserAndTradeAndProductKeyAndDocumentName(
            AppUser user,
            ManagedTrade trade,
            String productKey,
            String documentName
    );

    void deleteByTrade(ManagedTrade trade);
}
