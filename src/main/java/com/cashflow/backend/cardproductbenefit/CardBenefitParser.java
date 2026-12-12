
package com.cashflow.backend.cardproductbenefit;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class CardBenefitParser {

    private static final Pattern RATE_PATTERN =
        Pattern.compile(
            "(\\d+(?:\\.\\d+)?)\\s*%"
            + "[^%\\d]{0,40}?"
            + "(?:청구|결제일|즉시|포인트|하나머니)?\\s*(할인|적립|캐시백)"
        );

    private static final Map<String, List<String>> CATEGORIES =
        Map.ofEntries(
            Map.entry("CAFE",
                List.of("카페", "커피", "스타벅스", "투썸")),
            Map.entry("FOOD",
                List.of("음식점", "외식", "요식", "배달", "요기요", "쿠팡이츠", "맛집", "딜리버리")),
            Map.entry("TRANSPORT",
                List.of("대중교통", "버스", "지하철", "택시")),
            Map.entry("SHOPPING",
                List.of("쇼핑", "백화점", "쿠팡", "온라인몰")),
            Map.entry("CONVENIENCE",
                List.of("편의점", "GS25", "CU", "세븐일레븐")),
            Map.entry("MART",
                List.of("대형마트", "이마트", "홈플러스", "롯데마트")),
            Map.entry("SUBSCRIPTION",
                List.of("넷플릭스", "유튜브", "디즈니", "구독", "OTT", "스트리밍", "웨이브", "Wavve")),
            Map.entry("TELECOM",
                List.of("통신", "통신요금", "이동통신", "휴대폰", "통신비")),
            Map.entry("GAS",
                List.of("주유", "충전소")),
            Map.entry("MEDICAL",
                List.of("병원", "약국")),
            Map.entry("ENTERTAINMENT",
                List.of("영화", "CGV", "메가박스", "롯데시네마"))
        );

    public List<ParsedBenefit> parse(String text) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<ParsedBenefit> results = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        Matcher matcher = RATE_PATTERN.matcher(text);

        while (matcher.find()) {

            BigDecimal rate =
                new BigDecimal(matcher.group(1))
                    .movePointLeft(2);

            if (rate.signum() <= 0
                    || rate.compareTo(BigDecimal.ONE) > 0) {
                continue;
            }

            String type = switch (matcher.group(2)) {
                case "할인" -> "DISCOUNT";
                case "적립" -> "POINT";
                case "캐시백" -> "CASHBACK";
                default -> "UNKNOWN";
            };

            // Do not borrow a category from another percentage clause.
            int start = matcher.start();
            while (start > 0 && "\n\r·/|;%".indexOf(text.charAt(start - 1)) < 0
                    && matcher.start() - start < 80) start--;
            int end = matcher.end();
            String evidence = text.substring(start, end).replaceAll("\\s+", " ").trim();
            // Multiple percentages on one line are ambiguous: omit the candidate.
            int lineStart = text.lastIndexOf('\n', matcher.start()) + 1;
            int lineEnd = text.indexOf('\n', matcher.end());
            if (lineEnd < 0) lineEnd = text.length();
            String line = text.substring(lineStart, lineEnd);
            if (line.chars().filter(c -> c == '%').count() != 1) continue;

            List<String> matchedCategories = CATEGORIES.entrySet()
                .stream()
                .filter(entry -> entry.getValue()
                    .stream()
                    .anyMatch(word -> word.equals("CU") ? Pattern.compile("(?<![A-Za-z])CU(?![A-Za-z])").matcher(evidence).find() : evidence.contains(word)))
                .map(Map.Entry::getKey)
                .toList();

            String category = matchedCategories.size() == 1
                ? matchedCategories.get(0)
                : "UNKNOWN";

            String key = category + "|" + type
                + "|" + rate.stripTrailingZeros()
                + "|" + evidence;

            if (category.equals("UNKNOWN") || !seen.add(key)) {
                continue;
            }

            results.add(new ParsedBenefit(
                category,
                type,
                rate,
                evidence
            ));
        }

        return results;
    }

    public record ParsedBenefit(
        String category,
        String benefitType,
        BigDecimal benefitRate,
        String evidence
    ) {}
}
