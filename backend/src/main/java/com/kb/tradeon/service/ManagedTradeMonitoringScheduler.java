package com.kb.tradeon.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ManagedTradeMonitoringScheduler {

    private static final Logger log = LoggerFactory.getLogger(ManagedTradeMonitoringScheduler.class);

    private final ManagedTradeService managedTradeService;

    public ManagedTradeMonitoringScheduler(ManagedTradeService managedTradeService) {
        this.managedTradeService = managedTradeService;
    }

    @Scheduled(cron = "${tradeon.monitoring.cron:0 0 9 * * MON-FRI}", zone = "Asia/Seoul")
    public void refreshManagedTrades() {
        log.info("scheduled managed trade monitoring started");
        int refreshedCount = managedTradeService.refreshAllTradeStatuses();
        log.info("scheduled managed trade monitoring completed. refreshedCount={}", refreshedCount);
    }
}
