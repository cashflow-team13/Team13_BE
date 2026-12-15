package com.cashflow.backend.forecast;

import com.cashflow.backend.forecast.dto.ForecastResponse;

import lombok.RequiredArgsConstructor;

import com.cashflow.backend.forecast.dto.BalanceAlertResponse;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/forecasts")
public class ForecastController {

    private final ForecastService forecastService;

    // 사용자별 30일 잔액 예측 조회
    @GetMapping("/{userId}")
    public ForecastResponse getForecast(
            @PathVariable Long userId
    ) {
        return forecastService.getForecast(userId);
    }

    // 사용자별 잔액 위험 알림 조회
    @GetMapping("/{userId}/alerts")
    public BalanceAlertResponse getBalanceAlert(
            @PathVariable Long userId,
            @RequestParam BigDecimal minimumBalance
    ) {
        return forecastService.getBalanceAlert(
                userId,
                minimumBalance
        );
    }

}