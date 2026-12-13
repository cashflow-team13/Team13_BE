
package com.cashflow.backend.forecast.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DailyForecastResponse(
        LocalDate date,
        BigDecimal predictedIncome,
        BigDecimal predictedExpense,
        BigDecimal predictedBalance,
        Map<String, BigDecimal> predictedExpenseByCategory
) {

    // 기존 생성 방식 호환
    public DailyForecastResponse(
            LocalDate date,
            BigDecimal predictedIncome,
            BigDecimal predictedExpense,
            BigDecimal predictedBalance
    ) {
        this(
                date,
                predictedIncome,
                predictedExpense,
                predictedBalance,
                Map.of()
        );
    }
}
