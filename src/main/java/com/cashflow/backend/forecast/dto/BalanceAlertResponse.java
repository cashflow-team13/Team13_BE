
package com.cashflow.backend.forecast.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BalanceAlertResponse(
        Long userId,
        BigDecimal minimumBalance,
        boolean lowBalanceRisk,
        LocalDate firstRiskDate,
        BigDecimal predictedBalanceAtRisk,
        String alertMessage
) {
}
