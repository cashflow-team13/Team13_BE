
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

        for (CrawlResult card : collectOfficialDetails()) {
            results.putIfAbsent(card.success() ? card.cardCompany() + "|" + card.cardName() : card.sourceUrl(), card);
        }
        return new ArrayList<>(results.values());
    }

    private List<CrawlResult> collectOfficialDetails() {
        List<CrawlResult> results = new ArrayList<>();
        List<Source> seeds = List.of(
            new Source("KB국민카드", "https://m.kbcard.com/cards/credit-cards/kb-all-card", "h1"),
            new Source("하나카드", "https://www.hanacard.co.kr/OPI41000000D.web?CD_PD_SEQ=15857", "h3"),
            new Source("롯데카드", "https://www.lottecard.co.kr/app/LPCDADB_V100.lc?bId=69957&vtCdKndC=P14028-A14028", "h1")
        );
        for (Source seed : seeds) {
            try {
                Document doc = seed.company().equals("하나카드")
                    ? Jsoup.connect(seed.url()).userAgent("CashFlowStudentProject/1.0").timeout(20000).maxBodySize(5_000_000).get()
                    : fetchDetail(seed);
                doc.select("script,style,noscript,header,footer,nav").remove();
                Element heading = doc.selectFirst(seed.headingTag());
                if (seed.company().equals("하나카드")) {
                    heading = doc.select("h3").stream().filter(e -> e.text().contains("원더카드") && e.text().contains("DAILY")).findFirst().orElse(null);
                }
                String name = heading == null ? "" : heading.text().trim();
                if (seed.company().equals("KB국민카드") || seed.company().equals("롯데카드")) {
                    String expected = seed.company().equals("KB국민카드") ? "ALL 카드" : "LOCA 365 카드";
                    String page = doc.body().text();
                    if (!page.contains(expected)) throw new IllegalStateException("상품명 확인 실패: " + doc.title());
                    name = expected;
                }
                Element main = doc.selectFirst("main,#contents,#content");
                String content = (main == null ? doc.body() : main).wholeText().trim();
                if (!content.contains("연회비") || !BENEFIT_PATTERN.matcher(content).find()) {
                    content = doc.body().wholeText().trim();
                }
                if (name.isBlank() || name.length() > 100 || !content.contains("연회비") || !BENEFIT_PATTERN.matcher(content).find())
                    throw new IllegalStateException("상품 상세 정보 확인 실패: name=" + name + ", annualFee=" + content.contains("연회비") + ", benefit=" + BENEFIT_PATTERN.matcher(content).find() + ", title=" + doc.title());
                results.add(new CrawlResult(seed.company(), name, "CREDIT", doc.location(), content, LocalDateTime.now(), true, null));
            } catch (Exception e) {
                results.add(new CrawlResult(seed.company(), null, "CREDIT", seed.url(), null, LocalDateTime.now(), false, e.getMessage()));
            }
            try { Thread.sleep(1500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        return results;
    }

    private Document fetchDetail(Source seed) throws Exception {
        List<String> urls = switch (seed.company()) {
            case "KB국민카드" -> List.of(seed.url(), "https://card.kbcard.com/cards/products/credit-cards/kb-all-card");
            case "롯데카드" -> List.of("https://www.lottecard.co.kr/app/LPCDADB_V100.lc?vtCdKndC=P14028-A14028", seed.url());
            default -> List.of(seed.url());
        };
        Exception last = null;
        for (String url : urls) {
            try {
                Document doc = Jsoup.connect(url).userAgent("CashFlowStudentProject/1.0")
                    .timeout(20000).maxBodySize(5_000_000).get();
                String text = doc.body().text();
                String expected = switch (seed.company()) {
                    case "KB국민카드" -> "ALL 카드";
                    case "롯데카드" -> "LOCA 365 카드";
                    default -> "원더카드";
                };
                if (text.contains(expected) && text.contains("연회비") && BENEFIT_PATTERN.matcher(text).find()) return doc;
                last = new IllegalStateException("상세 본문 확인 실패: " + doc.title() + ", URL=" + url);
            } catch (Exception e) { last = e; }
            Thread.sleep(1500);
        }
        throw last == null ? new IllegalStateException("수집 실패") : last;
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
