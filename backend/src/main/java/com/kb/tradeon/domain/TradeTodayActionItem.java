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

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "trade_today_action_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_trade_today_action",
                columnNames = {"trade_id", "action_date", "action_text"}
        )
)
@Getter
@NoArgsConstructor
public class TradeTodayActionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trade_id", nullable = false)
    private ManagedTrade trade;

    @Column(name = "action_date", nullable = false)
    private LocalDate actionDate;

    @Column(name = "action_text", nullable = false, length = 300)
    private String actionText;

    @Column(nullable = false)
    private boolean checked;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public TradeTodayActionItem(AppUser user, ManagedTrade trade, LocalDate actionDate, String actionText) {
        this.user = user;
        this.trade = trade;
        this.actionDate = actionDate;
        this.actionText = actionText;
        this.checked = false;
        this.updatedAt = LocalDateTime.now();
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
        this.updatedAt = LocalDateTime.now();
    }
}
