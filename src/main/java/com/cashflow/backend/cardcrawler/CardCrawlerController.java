
package com.cashflow.backend.cardcrawler;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/card-crawler")
public class CardCrawlerController {

    private final CardCrawlerService crawlerService;
    private final CardDiscoveryService discoveryService;
    private final CardSyncService syncService;
    private final AdditionalCardCrawlerService additionalCrawlerService;

    private final CardUpdateScheduler scheduler;

    public CardCrawlerController(
            CardCrawlerService crawlerService,
            CardDiscoveryService discoveryService,
            CardSyncService syncService,
            AdditionalCardCrawlerService additionalCrawlerService,
            CardUpdateScheduler scheduler
    ) {
        this.crawlerService = crawlerService;
        this.discoveryService = discoveryService;
        this.syncService = syncService;
        this.additionalCrawlerService = additionalCrawlerService;
        this.scheduler = scheduler;
    }

    @GetMapping("/discover")
    public DiscoveryResponse discover() {

        List<String> urls =
            discoveryService.discoverShinhanCards();

        return new DiscoveryResponse(
            urls.size(),
            urls
        );
    }

    @PostMapping("/collect")
    public ResponseEntity<?> collect() {
        return sync();
    }

    @PostMapping("/sync")
    public ResponseEntity<?> sync() {

        if (!syncService.startSync()) {

            return ResponseEntity.status(409)
                .body(Map.of(
                    "message",
                    "이미 카드 수집 작업이 실행 중이거나 시작할 수 없습니다."
                ));
        }

        return ResponseEntity.accepted()
            .body(Map.of(
                "message",
                "카드 자동 수집 및 DB 갱신 시작",
                "state",
                "RUNNING"
            ));
    }

    @GetMapping("/schedule")
    public Map<String, Object> schedule() {
        return scheduler.configuration();
    }

    @GetMapping("/status")
    public CardSyncService.SyncStatus status() {

        return syncService.getStatus();
    }

    public record DiscoveryResponse(
        int totalCards,
        List<String> urls
    ) {}

    @GetMapping("/additional/preview")
    public List<CardCrawlerService.CrawlResult>
            previewAdditionalCards() {

        return additionalCrawlerService.collectCards();
    }
}
