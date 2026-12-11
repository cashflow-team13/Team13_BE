
package com.cashflow.backend.cardcrawler;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/card-crawler")
public class CardCrawlerController {

    private final CardCrawlerService crawlerService;
    private final CardDiscoveryService discoveryService;

    public CardCrawlerController(
            CardCrawlerService crawlerService,
            CardDiscoveryService discoveryService
    ) {
        this.crawlerService = crawlerService;
        this.discoveryService = discoveryService;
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
    public CollectionResponse collect() {

        List<CardCrawlerService.CrawlResult> results =
            crawlerService.collectCards();

        long success = results.stream()
            .filter(CardCrawlerService.CrawlResult::success)
            .count();

        return new CollectionResponse(
            results.size(),
            success,
            results.size() - success,
            results
        );
    }

    public record DiscoveryResponse(
        int totalCards,
        List<String> urls
    ) {}

    public record CollectionResponse(
        int totalCards,
        long successCount,
        long failedCount,
        List<CardCrawlerService.CrawlResult> cards
    ) {}
}
