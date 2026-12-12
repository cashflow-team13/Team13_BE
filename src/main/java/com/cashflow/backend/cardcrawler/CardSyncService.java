
package com.cashflow.backend.cardcrawler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Service;

import com.cashflow.backend.cardproduct.CardProductImportService;

import jakarta.annotation.PreDestroy;

@Service
public class CardSyncService {

    private final CardCrawlerService crawlerService;
    private final CardProductImportService importService;
    private final AdditionalCardCrawlerService additionalCrawlerService;

    private final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    private final AtomicBoolean running =
        new AtomicBoolean(false);

    private volatile SyncStatus status =
        new SyncStatus(
            "IDLE", 0, 0, 0, 0, 0,
            null, null, null
        );

    public CardSyncService(
            CardCrawlerService crawlerService,
            CardProductImportService importService,
            AdditionalCardCrawlerService additionalCrawlerService
    ) {
        this.crawlerService = crawlerService;
        this.importService = importService;
        this.additionalCrawlerService = additionalCrawlerService;
    }

    public synchronized boolean startSync() {

        if (!running.compareAndSet(false, true)) {
            return false;
        }

        status = new SyncStatus(
            "RUNNING", 0, 0, 0, 0, 0,
            LocalDateTime.now(), null, null
        );

        try {
            executor.submit(this::executeSync);
            return true;

        } catch (RuntimeException e) {

            status = new SyncStatus(
                "FAILED", 0, 0, 0, 0, 0,
                status.startedAt(),
                LocalDateTime.now(),
                e.getMessage()
            );

            running.set(false);
            return false;
        }
    }

    private void executeSync() {

        LocalDateTime startedAt = status.startedAt();

        int total = 0;
        int created = 0;
        int updated = 0;
        int unchanged = 0;
        int failed = 0;

        try {

            List<CardCrawlerService.CrawlResult> cards =
        new ArrayList<>();

    try {

        cards.addAll(crawlerService.collectCards());

    } catch (Exception e) {

        cards.add(new CardCrawlerService.CrawlResult(
            "신한카드",
            null,
            null,
            null,
            null,
            LocalDateTime.now(),
            false,
            e.getMessage()
        ));
    }

    cards.addAll(
        additionalCrawlerService.collectCards()
    );

            total = cards.size();

            for (var card : cards) {

                try {

                    switch (importService.save(card)) {

                        case CREATED -> created++;
                        case UPDATED -> updated++;
                        case UNCHANGED -> unchanged++;
                        case SKIPPED -> failed++;
                    }

                } catch (Exception e) {
                    failed++;
                }

                status = new SyncStatus(
                    "RUNNING",
                    total, created, updated,
                    unchanged, failed,
                    startedAt, null, null
                );
            }

            String resultState;

            if (total == 0 || failed == total) {
                resultState = "FAILED";
            } else if (failed > 0) {
                resultState = "PARTIAL_SUCCESS";
            } else {
                resultState = "COMPLETED";
            }

            status = new SyncStatus(
                resultState,
                total, created, updated,
                unchanged, failed,
                startedAt,
                LocalDateTime.now(),
                null
            );

        } catch (Exception e) {

            status = new SyncStatus(
                "FAILED",
                total, created, updated,
                unchanged, failed,
                startedAt,
                LocalDateTime.now(),
                e.getMessage()
            );

        } finally {
            running.set(false);
        }
    }

    public SyncStatus getStatus() {
        return status;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    public record SyncStatus(
        String state,
        int totalCards,
        int created,
        int updated,
        int unchanged,
        int failed,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        String error
    ) {}
}
