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
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "managed_trade_histories")
@Getter
@NoArgsConstructor
public class ManagedTradeHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trade_id", nullable = false)
    private ManagedTrade trade;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "current_rate", nullable = false)
    private double currentRate;

    @Column(name = "expected_krw_amount", nullable = false)
    private long expectedKrwAmount;

    @Column(name = "change_from_previous_krw", nullable = false)
    private long changeFromPreviousKrw;

    @Column(name = "estimated_loss_krw", nullable = false)
    private long estimatedLossKrw;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ManagedTradeHistory(
            ManagedTrade trade,
            LocalDate snapshotDate,
            double currentRate,
            long expectedKrwAmount,
            long changeFromPreviousKrw,
            long estimatedLossKrw,
            String status
    ) {
        this.trade = trade;
        this.snapshotDate = snapshotDate;
        this.currentRate = currentRate;
        this.expectedKrwAmount = expectedKrwAmount;
        this.changeFromPreviousKrw = changeFromPreviousKrw;
        this.estimatedLossKrw = estimatedLossKrw;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }
}
