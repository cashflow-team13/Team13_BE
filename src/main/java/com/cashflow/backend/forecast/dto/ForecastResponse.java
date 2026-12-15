
package com.cashflow.backend.forecast.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ForecastResponse(
        Long userId,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal currentBalance,
        BigDecimal totalPredictedIncome,
        BigDecimal totalPredictedExpense,
        BigDecimal endingBalance,
        List<DailyForecastResponse> dailyForecasts,
        Map<String, BigDecimal> totalPredictedExpenseByCategory
) {

    // 기존 생성 방식 호환
    public ForecastResponse(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal currentBalance,
            BigDecimal totalPredictedIncome,
            BigDecimal totalPredictedExpense,
            BigDecimal endingBalance,
            List<DailyForecastResponse> dailyForecasts
    ) {
        this(
                userId,
                startDate,
                endDate,
                currentBalance,
                totalPredictedIncome,
                totalPredictedExpense,
                endingBalance,
                dailyForecasts,
                Map.of()
        );
    }
}
