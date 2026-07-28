package com.kb.tradeon.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "user_document_checklist_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_user_document_checklist_item",
                columnNames = {"user_id", "product_key", "document_name"}
        )
)
@Getter
@NoArgsConstructor
public class UserDocumentChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "product_key", nullable = false, length = 120)
    private String productKey;

    @Column(name = "product_name", nullable = false, length = 120)
    private String productName;

    @Column(name = "document_name", nullable = false, length = 160)
    private String documentName;

    @Column(nullable = false)
    private boolean checked;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public UserDocumentChecklistItem(
            AppUser user,
            String productKey,
            String productName,
            String documentName,
            boolean checked
    ) {
        this.user = user;
        this.productKey = productKey;
        this.productName = productName;
        this.documentName = documentName;
        this.checked = checked;
        this.updatedAt = LocalDateTime.now();
    }

    public void update(boolean checked, String productName) {
        this.checked = checked;
        this.productName = productName;
        this.updatedAt = LocalDateTime.now();
    }
}
