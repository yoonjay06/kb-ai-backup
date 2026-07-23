package com.kb.tradeon.repository;

import com.kb.tradeon.domain.ExchangeRateCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ExchangeRateCacheRepository extends JpaRepository<ExchangeRateCache, Long> {

    List<ExchangeRateCache> findByStatCodeAndItemCodeAndRateDateBetweenOrderByRateDateAsc(
            String statCode,
            String itemCode,
            LocalDate startDate,
            LocalDate endDate
    );

    List<ExchangeRateCache> findByStatCodeAndItemCodeAndRateDateIn(
            String statCode,
            String itemCode,
            Collection<LocalDate> rateDates
    );
}
