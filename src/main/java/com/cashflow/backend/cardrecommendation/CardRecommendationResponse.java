
package com.cashflow.backend.cardrecommendation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record CardRecommendationResponse(
    Long userId,
    LocalDate startDate,
    LocalDate endDate,
    BigDecimal totalSpending,
    Map<String, BigDecimal> spendingByCategory,
    List<RecommendedCard> recommendations
) {
    public record RecommendedCard(
        Long cardId,
        String cardCompany,
        String cardName,
        String cardType,
        BigDecimal matchScore,
        BigDecimal illustrativeBenefit,
        List<String> matchedCategories,
        List<MatchedBenefit> matchedBenefits,
        String sourceUrl,
        LocalDateTime lastCollectedAt,
        String verificationStatus
    ) {}

    public record MatchedBenefit(
        String category,
        String benefitType,
        BigDecimal benefitRate,
        String evidence,
        String verificationStatus
    ) {}
}
