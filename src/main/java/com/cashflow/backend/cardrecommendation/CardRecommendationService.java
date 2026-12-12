
package com.cashflow.backend.cardrecommendation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.cashflow.backend.cardproduct.CardProduct;
import com.cashflow.backend.cardproduct.CardProductRepository;
import com.cashflow.backend.cardproductbenefit.CardProductBenefit;
import com.cashflow.backend.cardproductbenefit.CardProductBenefitRepository;
import com.cashflow.backend.transaction.Transaction;
import com.cashflow.backend.transaction.TransactionRepository;
import com.cashflow.backend.user.UserRepository;

@Service
public class CardRecommendationService {

    private final TransactionRepository transactionRepository;
    private final CardProductRepository productRepository;
    private final CardProductBenefitRepository benefitRepository;
    private final UserRepository userRepository;

    public CardRecommendationService(
            TransactionRepository transactionRepository,
            CardProductRepository productRepository,
            CardProductBenefitRepository benefitRepository,
            UserRepository userRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.productRepository = productRepository;
        this.benefitRepository = benefitRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CardRecommendationResponse recommend(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "사용자를 찾을 수 없습니다."
            );
        }

        LocalDate endDate = LocalDate.now(
            java.time.ZoneId.of("Asia/Seoul")
        );

        LocalDate startDate = endDate.minusDays(29);

        List<Transaction> transactions =
            transactionRepository
                .findByAccount_User_IdAndTypeAndTransactionDateBetween(
                    userId,
                    "EXPENSE",
                    startDate,
                    endDate
                );

        Map<String, BigDecimal> spending =
            new LinkedHashMap<>();

        BigDecimal totalSpending = BigDecimal.ZERO;

        for (Transaction transaction : transactions) {

            BigDecimal amount = transaction.getAmount();

            if (amount == null || amount.signum() <= 0) {
                continue;
            }

            String category = normalizeCategory(
                transaction.getCategory()
            );

            spending.merge(
                category,
                amount,
                BigDecimal::add
            );

            totalSpending = totalSpending.add(amount);
        }

        List<CardRecommendationResponse.RecommendedCard>
            recommendations = new ArrayList<>();

        if (totalSpending.signum() > 0) {

            for (CardProduct card : productRepository.findAll()) {

                // 최근 7일 이내 수집한 카드만 사용
                if (card.getLastCollectedAt() == null
                    || card.getLastCollectedAt().isBefore(
                        LocalDateTime.now().minusDays(7)
                    )) {
                    continue;
                }

                List<CardProductBenefit> benefits =
                    benefitRepository.findByCardProductId(
                        card.getId()
                    );

                Set<String> matchedCategories =
                    new LinkedHashSet<>();

                List<CardRecommendationResponse.MatchedBenefit>
                    matchedBenefits = new ArrayList<>();

                Set<String> seen = new HashSet<>();

                for (CardProductBenefit benefit : benefits) {

                    String category = benefit.getCategory();

                    if (category == null
                        || category.equals("UNKNOWN")
                        || category.equals("OTHER")
                        || !spending.containsKey(category)
                        || benefit.getBenefitRate() == null
                        || benefit.getBenefitRate().signum() <= 0
                        || benefit.getBenefitRate().compareTo(BigDecimal.ONE) > 0
                        || !("PENDING".equals(benefit.getVerificationStatus())
                            || "VERIFIED".equals(benefit.getVerificationStatus()))) {
                        continue;
                    }

                    matchedCategories.add(category);

                    String key = category
                        + "|" + benefit.getBenefitType()
                        + "|" + benefit.getBenefitRate()
                            .stripTrailingZeros();

                    if (!seen.add(key)) {
                        continue;
                    }

                    matchedBenefits.add(
                        new CardRecommendationResponse.MatchedBenefit(
                            category,
                            benefit.getBenefitType(),
                            benefit.getBenefitRate(),
                            benefit.getEvidence(),
                            benefit.getVerificationStatus()
                        )
                    );
                }

                if (matchedCategories.isEmpty()) {
                    continue;
                }

                BigDecimal matchedSpending = BigDecimal.ZERO;
                BigDecimal illustrativeBenefit = BigDecimal.ZERO;

                for (String category : matchedCategories) {

                    matchedSpending = matchedSpending.add(
                        spending.get(category)
                    );
                    BigDecimal bestRate = matchedBenefits.stream()
                        .filter(b -> category.equals(b.category()))
                        .map(CardRecommendationResponse.MatchedBenefit::benefitRate)
                        .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    illustrativeBenefit = illustrativeBenefit.add(spending.get(category).multiply(bestRate));
                }

                BigDecimal matchScore = matchedSpending
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                        totalSpending,
                        2,
                        RoundingMode.HALF_UP
                    );

                recommendations.add(
                    new CardRecommendationResponse.RecommendedCard(
                        card.getId(),
                        card.getCardCompany(),
                        card.getCardName(),
                        card.getCardType(),
                        matchScore,
                        illustrativeBenefit.setScale(2, RoundingMode.HALF_UP),
                        List.copyOf(matchedCategories),
                        matchedBenefits,
                        card.getSourceUrl(),
                        card.getLastCollectedAt(),
                        "UNVERIFIED_CANDIDATE"
                    )
                );
            }
        }

        recommendations.sort(
            Comparator.comparing(
                CardRecommendationResponse
                    .RecommendedCard::illustrativeBenefit
            ).reversed()
            .thenComparing(CardRecommendationResponse.RecommendedCard::matchScore, Comparator.reverseOrder())
            .thenComparing(
                CardRecommendationResponse
                    .RecommendedCard::cardId
            )
        );

        return new CardRecommendationResponse(
            userId,
            startDate,
            endDate,
            totalSpending,
            spending,
            recommendations.stream().limit(5).toList()
        );
    }

    private String normalizeCategory(String category) {

        if (category == null || category.isBlank()) {
            return "OTHER";
        }

        String value = category
            .trim()
            .toUpperCase(Locale.ROOT);

        return switch (value) {

            case "CAFE", "COFFEE", "카페", "커피"
                -> "CAFE";

            case "FOOD", "DINING", "RESTAURANT",
                 "식비", "음식", "음식점", "외식", "배달"
                -> "FOOD";

            case "TRANSPORT", "TRANSPORTATION",
                 "교통", "교통비", "대중교통", "택시"
                -> "TRANSPORT";

            case "SHOPPING", "쇼핑", "의류", "온라인쇼핑"
                -> "SHOPPING";

            case "CONVENIENCE", "편의점"
                -> "CONVENIENCE";

            case "MART", "GROCERY", "마트", "장보기"
                -> "MART";

            case "SUBSCRIPTION", "구독", "구독료", "OTT"
                -> "SUBSCRIPTION";

            case "TELECOM", "통신", "통신비", "통신요금"
                -> "TELECOM";

            case "GAS", "FUEL", "주유", "주유비"
                -> "GAS";

            case "MEDICAL", "HEALTH", "의료", "병원", "약국"
                -> "MEDICAL";

            case "ENTERTAINMENT", "CULTURE",
                 "문화", "문화생활", "영화", "여가"
                -> "ENTERTAINMENT";

            default -> "OTHER";
        };
    }
}
