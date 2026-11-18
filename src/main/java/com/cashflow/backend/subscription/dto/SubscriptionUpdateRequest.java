
package com.cashflow.backend.subscription.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SubscriptionUpdateRequest(
        Long userId,
        BigDecimal price,
        LocalDate nextPaymentDate,
        String billingCycle
) {}
