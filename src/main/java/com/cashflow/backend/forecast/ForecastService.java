
package com.cashflow.backend.forecast;

import com.cashflow.backend.account.Account;
import com.cashflow.backend.account.AccountRepository;
import com.cashflow.backend.transaction.Transaction;
import com.cashflow.backend.transaction.TransactionRepository;
import com.cashflow.backend.subscription.SubscriptionDetectionService;
import com.cashflow.backend.subscription.dto.SubscriptionDetectionResponse;
import com.cashflow.backend.forecast.dto.DailyForecastResponse;
import com.cashflow.backend.forecast.dto.ForecastResponse;
import com.cashflow.backend.forecast.dto.BalanceAlertResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ForecastService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final SubscriptionDetectionService subscriptionDetectionService;

    private static final int FORECAST_DAYS = 30;
    private static final int HISTORY_DAYS = 90;

    private static final int MIN_INTERVAL = 26;
    private static final int MAX_INTERVAL = 35;
    private static final int MIN_PAYMENT_COUNT = 3;

    private static final BigDecimal AMOUNT_TOLERANCE =
            new BigDecimal("0.10");

    private static final ZoneId KOREA_ZONE =
            ZoneId.of("Asia/Seoul");


    // 1. 실제 DB 데이터를 이용한 30일 예측
    public ForecastResponse getForecast(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "사용자 ID가 필요합니다."
            );
        }

        List<Account> accounts =
                accountRepository.findByUser_Id(userId);

        if (accounts.isEmpty()) {
            throw new IllegalArgumentException(
                    "등록된 계좌가 없습니다."
            );
        }

        BigDecimal currentBalance = accounts.stream()
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate today = LocalDate.now(KOREA_ZONE);

        LocalDate historyStartDate =
                today.minusDays(HISTORY_DAYS - 1);

        LocalDate variableStartDate =
                today.minusDays(29);

        LocalDate endDate =
                today.plusDays(FORECAST_DAYS);

        Map<LocalDate, BigDecimal> incomeByDate =
                new HashMap<>();

        Map<LocalDate, BigDecimal> expenseByDate =
                new HashMap<>();

        Map<LocalDate, Map<String, BigDecimal>>
                expenseCategoryByDate = new HashMap<>();

        Map<String, BigDecimal> variableExpenseByCategory =
                new HashMap<>();

        LocalDate earliestVariableExpenseDate = null;

        // 2. 계좌별 거래 분석
        for (Account account : accounts) {

            List<Transaction> transactions =
                    transactionRepository
                            .findByAccountIdAndTransactionDateBetween(
                                    account.getId(),
                                    historyStartDate,
                                    today
                            );

            // 3. 반복 지출 탐지
            List<SubscriptionDetectionResponse> recurringExpenses =
                    subscriptionDetectionService.detect(
                            account.getId()
                    );

            Set<String> recurringMerchantNames =
                    new HashSet<>();

            for (SubscriptionDetectionResponse pattern
                    : recurringExpenses) {

                if (pattern.lastPaymentDate() == null
                        || pattern.lastPaymentDate()
                        .isBefore(historyStartDate)) {
                    continue;
                }

                String merchantName =
                        normalizeMerchantName(
                                pattern.merchantName()
                        );

                recurringMerchantNames.add(merchantName);

                String category =
                        findCategoryForMerchant(
                                transactions,
                                merchantName
                        );

                LocalDate nextPaymentDate =
                        pattern.lastPaymentDate().plusMonths(1);

                addMonthlyRecurring(
                        expenseByDate,
                        expenseCategoryByDate,
                        category,
                        pattern.averageAmount(),
                        nextPaymentDate,
                        today,
                        endDate
                );
            }

            // 4. 반복 수입 탐지
            List<RecurringPattern> recurringIncomes =
                    findRecurringPatterns(
                            transactions,
                            "INCOME"
                    );

            for (RecurringPattern pattern : recurringIncomes) {

                LocalDate nextIncomeDate =
                        pattern.lastPaymentDate().plusMonths(1);

                addMonthlyRecurring(
                        incomeByDate,
                        null,
                        null,
                        pattern.averageAmount(),
                        nextIncomeDate,
                        today,
                        endDate
                );
            }

            // 5. 일반 소비 카테고리별 집계
            for (Transaction transaction : transactions) {

                if (!"EXPENSE".equals(transaction.getType())) {
                    continue;
                }

                if (transaction.getAmount() == null
                        || transaction.getAmount().signum() <= 0
                        || transaction.getTransactionDate() == null) {
                    continue;
                }

                LocalDate transactionDate =
                        transaction.getTransactionDate();

                if (transactionDate.isBefore(variableStartDate)
                        || transactionDate.isAfter(today)) {
                    continue;
                }

                String merchantName =
                        normalizeMerchantName(
                                transaction.getMerchantName()
                        );

                if (recurringMerchantNames.contains(merchantName)) {
                    continue;
                }

                String category =
                        normalizeCategory(
                                transaction.getCategory()
                        );

                variableExpenseByCategory.merge(
                        category,
                        transaction.getAmount(),
                        BigDecimal::add
                );

                if (earliestVariableExpenseDate == null
                        || transactionDate.isBefore(
                        earliestVariableExpenseDate
                )) {

                    earliestVariableExpenseDate =
                            transactionDate;
                }
            }
        }

        // 6. 일반 소비의 하루 평균 계산
        if (earliestVariableExpenseDate != null) {

            long observedDays =
                    ChronoUnit.DAYS.between(
                            earliestVariableExpenseDate,
                            today
                    ) + 1;

            if (observedDays > 0) {

                for (Map.Entry<String, BigDecimal> entry
                        : variableExpenseByCategory.entrySet()) {

                    String category = entry.getKey();

                    BigDecimal dailyAmount =
                            entry.getValue().divide(
                                    BigDecimal.valueOf(observedDays),
                                    2,
                                    RoundingMode.HALF_UP
                            );

                    for (int i = 1; i <= FORECAST_DAYS; i++) {

                        LocalDate date = today.plusDays(i);

                        expenseByDate.merge(
                                date,
                                dailyAmount,
                                BigDecimal::add
                        );

                        expenseCategoryByDate
                                .computeIfAbsent(
                                        date,
                                        key -> new HashMap<>()
                                )
                                .merge(
                                        category,
                                        dailyAmount,
                                        BigDecimal::add
                                );
                    }
                }
            }
        }

        // 7. 최종 예측 계산
        return calculateForecast(
                userId,
                currentBalance,
                incomeByDate,
                expenseByDate,
                expenseCategoryByDate
        );
    }


    // 8. 반복 수입 패턴 탐지
    private List<RecurringPattern> findRecurringPatterns(
            List<Transaction> transactions,
            String type
    ) {

        Map<String, List<Transaction>> grouped =
                transactions.stream()
                        .filter(t -> type.equals(t.getType()))
                        .filter(t -> t.getMerchantName() != null)
                        .filter(t -> !t.getMerchantName().isBlank())
                        .filter(t -> t.getTransactionDate() != null)
                        .filter(t -> t.getAmount() != null)
                        .filter(t -> t.getAmount().signum() > 0)
                        .collect(Collectors.groupingBy(
                                t -> normalizeMerchantName(
                                        t.getMerchantName()
                                )
                        ));

        List<RecurringPattern> results =
                new ArrayList<>();

        for (List<Transaction> group : grouped.values()) {

            List<Transaction> sorted =
                    group.stream()
                            .sorted(Comparator.comparing(
                                    Transaction::getTransactionDate
                            ))
                            .toList();

            List<Transaction> bestPattern =
                    findBestPattern(sorted);

            if (bestPattern.size() < MIN_PAYMENT_COUNT) {
                continue;
            }

            BigDecimal total = bestPattern.stream()
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal averageAmount =
                    total.divide(
                            BigDecimal.valueOf(bestPattern.size()),
                            0,
                            RoundingMode.HALF_UP
                    );

            LocalDate lastPaymentDate =
                    bestPattern.get(bestPattern.size() - 1)
                            .getTransactionDate();

            results.add(
                    new RecurringPattern(
                            averageAmount,
                            lastPaymentDate
                    )
            );
        }

        return results;
    }


    // 9. 가장 긴 반복 패턴 탐색
    private List<Transaction> findBestPattern(
            List<Transaction> transactions
    ) {

        List<Transaction> bestPattern =
                new ArrayList<>();

        for (int i = 0; i < transactions.size(); i++) {

            List<Transaction> pattern =
                    new ArrayList<>();

            pattern.add(transactions.get(i));

            Transaction last = transactions.get(i);

            for (int j = i + 1; j < transactions.size(); j++) {

                Transaction current = transactions.get(j);

                long interval =
                        ChronoUnit.DAYS.between(
                                last.getTransactionDate(),
                                current.getTransactionDate()
                        );

                if (interval < MIN_INTERVAL) {
                    continue;
                }

                if (interval > MAX_INTERVAL) {
                    break;
                }

                if (!isSimilarAmount(
                        pattern.get(0).getAmount(),
                        current.getAmount()
                )) {
                    continue;
                }

                pattern.add(current);
                last = current;
            }

            if (pattern.size() > bestPattern.size()) {
                bestPattern = pattern;
            }
        }

        return bestPattern;
    }


    // 10. 금액 유사성 검사
    private boolean isSimilarAmount(
            BigDecimal referenceAmount,
            BigDecimal currentAmount
    ) {

        BigDecimal difference =
                referenceAmount.subtract(currentAmount).abs();

        BigDecimal tolerance =
                referenceAmount.multiply(AMOUNT_TOLERANCE);

        return difference.compareTo(tolerance) <= 0;
    }


    // 11. 반복 지출 카테고리 찾기
    private String findCategoryForMerchant(
            List<Transaction> transactions,
            String merchantName
    ) {

        return transactions.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .filter(t -> t.getMerchantName() != null)
                .filter(t -> t.getTransactionDate() != null)
                .filter(t -> normalizeMerchantName(
                        t.getMerchantName()
                ).equals(merchantName))
                .filter(t -> t.getCategory() != null)
                .filter(t -> !t.getCategory().isBlank())
                .max(Comparator.comparing(
                        Transaction::getTransactionDate
                ))
                .map(t -> normalizeCategory(t.getCategory()))
                .orElse("기타");
    }


    // 12. 월간 반복 거래 반영
    private void addMonthlyRecurring(
            Map<LocalDate, BigDecimal> amounts,
            Map<LocalDate, Map<String, BigDecimal>> categoryAmounts,
            String category,
            BigDecimal amount,
            LocalDate nextPaymentDate,
            LocalDate today,
            LocalDate endDate
    ) {

        if (amounts == null
                || amount == null
                || amount.signum() <= 0
                || nextPaymentDate == null) {
            return;
        }

        LocalDate paymentDate = nextPaymentDate;

        while (!paymentDate.isAfter(today)) {
            paymentDate = paymentDate.plusMonths(1);
        }

        while (!paymentDate.isAfter(endDate)) {

            amounts.merge(
                    paymentDate,
                    amount,
                    BigDecimal::add
            );

            if (categoryAmounts != null) {

                categoryAmounts
                        .computeIfAbsent(
                                paymentDate,
                                key -> new HashMap<>()
                        )
                        .merge(
                                normalizeCategory(category),
                                amount,
                                BigDecimal::add
                        );
            }

            paymentDate = paymentDate.plusMonths(1);
        }
    }


    // 13. 카테고리 이름 정리
    private String normalizeCategory(String category) {

        if (category == null || category.isBlank()) {
            return "기타";
        }

        return category.trim();
    }


    // 거래처명 정리
    private String normalizeMerchantName(String merchantName) {

        if (merchantName == null) {
            return "";
        }

        return merchantName.trim().toLowerCase(Locale.ROOT);
    }


    // 14. 기존 계산 방식과의 호환
    public ForecastResponse calculateForecast(
            Long userId,
            BigDecimal currentBalance,
            Map<LocalDate, BigDecimal> predictedIncomeByDate,
            Map<LocalDate, BigDecimal> predictedExpenseByDate
    ) {

        return calculateForecast(
                userId,
                currentBalance,
                predictedIncomeByDate,
                predictedExpenseByDate,
                new HashMap<>()
        );
    }


    // 15. 카테고리별 금액을 포함한 잔액 계산
    public ForecastResponse calculateForecast(
            Long userId,
            BigDecimal currentBalance,
            Map<LocalDate, BigDecimal> predictedIncomeByDate,
            Map<LocalDate, BigDecimal> predictedExpenseByDate,
            Map<LocalDate, Map<String, BigDecimal>>
                    predictedExpenseByCategory
    ) {

        if (userId == null || currentBalance == null) {
            throw new IllegalArgumentException(
                    "사용자 ID와 현재 잔액이 필요합니다."
            );
        }

        LocalDate startDate = LocalDate.now(KOREA_ZONE);
        LocalDate endDate =
                startDate.plusDays(FORECAST_DAYS);

        BigDecimal totalPredictedIncome = BigDecimal.ZERO;
        BigDecimal totalPredictedExpense = BigDecimal.ZERO;

        BigDecimal currentPredictedBalance =
                currentBalance;

        Map<String, BigDecimal> totalExpenseByCategory =
                new HashMap<>();

        List<DailyForecastResponse> dailyForecasts =
                new ArrayList<>();

        for (int i = 1; i <= FORECAST_DAYS; i++) {

            LocalDate date = startDate.plusDays(i);

            BigDecimal income =
                    getAmount(predictedIncomeByDate, date);

            BigDecimal expense =
                    getAmount(predictedExpenseByDate, date);

            currentPredictedBalance =
                    currentPredictedBalance
                            .add(income)
                            .subtract(expense);

            totalPredictedIncome =
                    totalPredictedIncome.add(income);

            totalPredictedExpense =
                    totalPredictedExpense.add(expense);

            Map<String, BigDecimal> dailyCategoryAmounts =
                    new HashMap<>();

            if (predictedExpenseByCategory != null
                    && predictedExpenseByCategory.get(date) != null) {

                dailyCategoryAmounts.putAll(
                        predictedExpenseByCategory.get(date)
                );
            }

            dailyCategoryAmounts.forEach((category, amount) ->
                    totalExpenseByCategory.merge(
                            category,
                            amount,
                            BigDecimal::add
                    )
            );

            dailyForecasts.add(
                    new DailyForecastResponse(
                            date,
                            income,
                            expense,
                            currentPredictedBalance,
                            Map.copyOf(dailyCategoryAmounts)
                    )
            );
        }

        return new ForecastResponse(
                userId,
                startDate,
                endDate,
                currentBalance,
                totalPredictedIncome,
                totalPredictedExpense,
                currentPredictedBalance,
                dailyForecasts,
                Map.copyOf(totalExpenseByCategory)
        );
    }


    // 16. 날짜별 금액 조회
    private BigDecimal getAmount(
            Map<LocalDate, BigDecimal> amounts,
            LocalDate date
    ) {

        if (amounts == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal amount = amounts.get(date);

        if (amount == null) {
            return BigDecimal.ZERO;
        }

        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    "예상 금액은 음수일 수 없습니다."
            );
        }

        return amount;
    }


    // 17. 잔액 위험 알림 조회
    public BalanceAlertResponse getBalanceAlert(
            Long userId,
            BigDecimal minimumBalance
    ) {

        if (minimumBalance == null
                || minimumBalance.signum() < 0) {

            throw new IllegalArgumentException(
                    "최소 잔액 기준은 0 이상이어야 합니다."
            );
        }

        // 기존 30일 예측 결과 활용
        ForecastResponse forecast = getForecast(userId);

        // 기준 잔액 이하로 떨어지는 첫 날짜 탐색
        DailyForecastResponse riskDay =
                forecast.dailyForecasts().stream()
                        .filter(day ->
                                day.predictedBalance()
                                        .compareTo(minimumBalance) <= 0
                        )
                        .findFirst()
                        .orElse(null);

        // 위험 날짜가 없는 경우
        if (riskDay == null) {

            return new BalanceAlertResponse(
                    userId,
                    minimumBalance,
                    false,
                    null,
                    null,
                    "향후 30일 동안 잔액 부족 위험이 없습니다."
            );
        }

        // 위험 날짜가 발견된 경우
        return new BalanceAlertResponse(
                userId,
                minimumBalance,
                true,
                riskDay.date(),
                riskDay.predictedBalance(),
                "예상 잔액이 설정한 최소 잔액 이하로 감소합니다."
        );
    }


    // 반복 거래 패턴 데이터
    private record RecurringPattern(
            BigDecimal averageAmount,
            LocalDate lastPaymentDate
    ) {
    }

}
