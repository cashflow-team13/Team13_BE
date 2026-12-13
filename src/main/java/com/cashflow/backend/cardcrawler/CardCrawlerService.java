
package com.cashflow.backend.cardcrawler;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

@Service
public class CardCrawlerService {

    private final CardDiscoveryService discoveryService;

    private static final Pattern BENEFIT_PATTERN =
        Pattern.compile(
            "\\d+(?:\\.\\d+)?\\s*%\\s*(?:할인|적립|캐시백)"
            + "|[\\d,]+\\s*원\\s*(?:할인|적립|캐시백)"
            + "|[\\d,]+\\s*(?:포인트|마일리지)"
        );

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

            try {
                Thread.sleep(1000);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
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

        Element main = document.selectFirst(
            "main, #contents, #content, #container"
        );

        if (main == null) {
            main = document.body();
        }

        String content = main.wholeText()
            .replaceAll("\\{\\{.*?\\}\\}", " ")
            .replaceAll("[ \t]+", " ")
            .trim();

        if (cardName.isBlank()
                || content.length() < 200
                || !BENEFIT_PATTERN.matcher(content).find()) {

            throw new IllegalStateException(
                "실제 할인 또는 적립 정보 확인 실패"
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
