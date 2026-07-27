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
        name = "trade_document_checklist_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_trade_document_checklist_item",
                columnNames = {"trade_id", "product_key", "document_name"}
        )
)
@Getter
@NoArgsConstructor
public class TradeDocumentChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trade_id", nullable = false)
    private ManagedTrade trade;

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

    public TradeDocumentChecklistItem(
            AppUser user,
            ManagedTrade trade,
            String productKey,
            String productName,
            String documentName,
            boolean checked
    ) {
        this.user = user;
        this.trade = trade;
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
