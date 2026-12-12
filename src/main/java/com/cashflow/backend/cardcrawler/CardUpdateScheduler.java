
package com.cashflow.backend.cardcrawler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CardUpdateScheduler {

    private final CardSyncService syncService;

    @Value("${cashflow.card.sync.enabled:true}")
    private boolean enabled;

    @Value("${cashflow.card.sync.cron:0 0 3 * * *}")
    private String cron;

    @Value("${cashflow.card.sync.zone:Asia/Seoul}")
    private String zone;

    public java.util.Map<String, Object> configuration() {
        return java.util.Map.of("enabled", enabled, "cron", cron, "zone", zone);
    }

    public CardUpdateScheduler(
            CardSyncService syncService
    ) {
        this.syncService = syncService;
    }

    @Scheduled(
        cron = "${cashflow.card.sync.cron:0 0 3 * * *}",
        zone = "${cashflow.card.sync.zone:Asia/Seoul}"
    )
    public void updateCards() {

        if (enabled) {
            syncService.startSync();
        }
    }
}
