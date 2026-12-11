
package com.cashflow.backend.cardcrawler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CardUpdateScheduler {

    private final CardSyncService syncService;

    @Value("${cashflow.card.sync.enabled:false}")
    private boolean enabled;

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
