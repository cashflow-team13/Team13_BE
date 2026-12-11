
package com.cashflow.backend.cardcrawler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

@Service
public class CardCrawlerService {

    private final CardDiscoveryService discoveryService;

    public CardCrawlerService(
            CardDiscoveryService discoveryService
    ) {
        this.discoveryService = discoveryService;
    }

    public List<CrawlResult> collectCards() {

        List<String> urls =
            discoveryService.discoverShinhanCards();

        List<CrawlResult> results = new ArrayList<>();

        for (String url : urls) {

            try {

                results.add(collect(url));

                Thread.sleep(1000);

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                break;

            } catch (Exception e) {

                results.add(new CrawlResult(
                    "신한카드",
                    null,
                    cardType(url),
                    url,
                    null,
                    LocalDateTime.now(),
                    false,
                    e.getMessage()
                ));
            }
        }

        return results;
    }

    private CrawlResult collect(String url)
            throws Exception {

        Document document = Jsoup.connect(url)
            .userAgent("CashFlowStudentProject/1.0")
            .timeout(20000)
            .maxBodySize(5_000_000)
            .get();

        Element title = document.selectFirst(
            "meta[property=og:title]"
        );

        String cardName = title != null
            ? title.attr("content")
            : document.title();

        cardName = cardName
            .replaceAll("\\s*[|<]\\s*신한카드.*$", "")
            .trim();

        document.select(
            "script, style, noscript, header, footer, nav"
        ).remove();

        String content = document.body().text();

        if (cardName.isBlank()
                || content.length() < 300
                || !content.contains("혜택")
                || !(content.contains("할인")
                    || content.contains("적립")
                    || content.contains("캐시백")
                    || content.contains("마일리지"))) {

            throw new IllegalStateException(
                "유효한 카드 혜택을 확인하지 못했습니다."
            );
        }

        return new CrawlResult(
            "신한카드",
            cardName,
            cardType(url),
            url,
            content,
            LocalDateTime.now(),
            true,
            null
        );
    }

    private String cardType(String url) {

        return url.contains("/check/")
            ? "CHECK" : "CREDIT";
    }

    public record CrawlResult(
        String cardCompany,
        String cardName,
        String cardType,
        String sourceUrl,
        String benefitText,
        LocalDateTime collectedAt,
        boolean success,
        String error
    ) {}
}
