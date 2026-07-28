package com.kb.tradeon.repository;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.UserDocumentChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserDocumentChecklistRepository extends JpaRepository<UserDocumentChecklistItem, Long> {

    List<UserDocumentChecklistItem> findByUserOrderByProductNameAscDocumentNameAsc(AppUser user);

    Optional<UserDocumentChecklistItem> findByUserAndProductKeyAndDocumentName(
            AppUser user,
            String productKey,
            String documentName
    );
}
