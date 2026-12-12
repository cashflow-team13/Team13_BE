
package com.cashflow.backend.cardcrawler;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.cashflow.backend.cardcrawler
    .CardCrawlerService.CrawlResult;

@Service
public class AdditionalCardCrawlerService {

    private record Source(
        String company,
        String url,
        String headingTag
    ) {}

    private static final List<Source> SOURCES = List.of(

        new Source(
            "삼성카드",
            "https://www.samsungcard-ad.com/cards/recommended",
            "h3"
        ),

        new Source(
            "삼성카드",
            "https://www.samsungcard-ad.com/cards/new",
            "h3"
        ),

        new Source(
            "현대카드",
            "https://card.hyundaicard.com/card/어디서나적립할인.hdc",
            "h2"
        ),

        new Source(
            "현대카드",
            "https://card.hyundaicard.com/card/실적조건없이적립할인.hdc",
            "h2"
        ),

        new Source(
            "현대카드",
            "https://card.hyundaicard.com/card/프리미엄.hdc",
            "h2"
        )
    );

    private static final Pattern BENEFIT_PATTERN =
        Pattern.compile(
            "\\d+(?:\\.\\d+)?\\s*%"
            + "[^%]{0,45}?"
            + "(?:할인|적립|캐시백)"
        );

    public List<CrawlResult> collectCards() {

        Map<String, CrawlResult> results =
            new LinkedHashMap<>();

        for (Source source : SOURCES) {

            try {

                List<CrawlResult> cards = collect(source);

                for (CrawlResult card : cards) {

                    String key = card.cardCompany()
                        + "|" + card.cardName();

                    results.putIfAbsent(key, card);
                }

            } catch (Exception e) {

                results.put(
                    source.url(),
                    new CrawlResult(
                        source.company(),
                        null,
                        "CREDIT",
                        source.url(),
                        null,
                        LocalDateTime.now(),
                        false,
                        e.getMessage()
                    )
                );
            }

            try {
                Thread.sleep(1500);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        return new ArrayList<>(results.values());
    }

    private List<CrawlResult> collect(Source source)
            throws Exception {

        Document document = Jsoup.connect(source.url())
            .userAgent("CashFlowStudentProject/1.0")
            .timeout(20000)
            .maxBodySize(5_000_000)
            .get();

        document.select(
            "script, style, noscript, header, footer, nav"
        ).remove();

        List<CrawlResult> cards = new ArrayList<>();

        String[] currentName = {null};
        StringBuilder content = new StringBuilder();

        NodeTraversor.traverse(new NodeVisitor() {

            @Override
            public void head(Node node, int depth) {

                if (node instanceof Element element) {

                    String tag = element.normalName();

                    if (tag.matches("h[1-6]")) {

                        int level =
                            Integer.parseInt(tag.substring(1));

                        int targetLevel =
                            Integer.parseInt(
                                source.headingTag().substring(1)
                            );

                        if (level <= targetLevel) {

                            addCard(
                                cards,
                                source,
                                currentName[0],
                                content.toString()
                            );

                            content.setLength(0);

                            currentName[0] =
                                tag.equals(source.headingTag())
                                ? element.text().trim()
                                : null;
                        }
                    }
                }

                if (node instanceof TextNode textNode
                        && currentName[0] != null) {

                    content.append(textNode.text())
                        .append(" ");
                }
            }

            @Override
            public void tail(Node node, int depth) {
            }

        }, document.body());

        addCard(
            cards,
            source,
            currentName[0],
            content.toString()
        );

        if (cards.isEmpty()) {

            throw new IllegalStateException(
                "상품별 혜택을 발견하지 못했습니다: "
                + source.url()
            );
        }

        return cards;
    }

    private void addCard(
            List<CrawlResult> cards,
            Source source,
            String name,
            String rawText
    ) {

        if (name == null || name.isBlank()) {
            return;
        }

        if (name.length() > 100
                || name.contains("확인해")
                || name.contains("이용 안내")
                || name.contains("유의사항")
                || name.contains("추천카드")
                || name.contains("신규카드")) {
            return;
        }

        String content = rawText
            .replaceAll("\\{\\{.*?\\}\\}", " ")
            .replaceAll("\\s+", " ")
            .trim();

        if (!content.contains("연회비")
                || !BENEFIT_PATTERN.matcher(content).find()) {
            return;
        }

        cards.add(new CrawlResult(
            source.company(),
            name,
            "CREDIT",
            source.url(),
            content,
            LocalDateTime.now(),
            true,
            null
        ));
    }
}
