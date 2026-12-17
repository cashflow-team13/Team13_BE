
package com.cashflow.backend.mockaroo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;

import com.cashflow.backend.transaction.dto.MockTransactionResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CashFlowSampleDataService {

    private final MockarooClient mockarooClient;

    public List<MockTransactionResponse> generateSampleData(
        int months,
        int count
) {
    if (months < 1 || months > 6) {
        throw new IllegalArgumentException(
                "생성 기간은 1~6개월이어야 합니다."
        );
    }

    if (count < 1 || count > 1000) {
        throw new IllegalArgumentException(
                "거래 개수는 1~1000 사이여야 합니다."
        );
    }

    LocalDate today = LocalDate.now();
    LocalDate startDate = today.minusMonths(months);

    ThreadLocalRandom random = ThreadLocalRandom.current();

    List<MockTransactionResponse> result = new ArrayList<>();

    long days = today.toEpochDay()
            - startDate.toEpochDay() + 1;

    // 1. Mockaroo 일반 소비 데이터
    List<MockTransactionResponse> mockData =
            mockarooClient.getTransactions(count);

    for (MockTransactionResponse transaction : mockData) {

        String merchant = transaction.merchantName();

        if (merchant == null || merchant.isBlank()) {
            continue;
        }

        String category = transaction.category();

        if (category == null || category.isBlank()) {
            category = "기타";
        }

        // 구독 및 급여 중복 생성 방지
        if ("구독".equals(category)
                || "급여".equals(category)
                || "INCOME".equals(transaction.type())
                || List.of("넷플릭스", "유튜브 프리미엄",
                           "티빙", "디즈니+", "뮤직박스")
                       .contains(merchant.trim())) {
            continue;
        }

        // 최근 3개월 내 거래 날짜 생성
        LocalDate date = startDate.plusDays(
                random.nextLong(days)
        );

        // 분류별 현실적인 소비 금액 생성
        long amount = switch (category) {
            case "식비" ->
                random.nextInt(80, 251) * 100L;

            case "카페" ->
                random.nextInt(30, 81) * 100L;

            case "교통", "교통비" ->
                random.nextInt(15, 51) * 100L;

            case "쇼핑" ->
                random.nextInt(100, 801) * 100L;

            case "생활" ->
                random.nextInt(30, 301) * 100L;

            default ->
                random.nextInt(30, 201) * 100L;
        };

        result.add(new MockTransactionResponse(
                BigDecimal.valueOf(amount),
                "EXPENSE",
                category,
                merchant,
                date
        ));
    }

    // 2. 교통비 데이터 추가
    for (LocalDate date = startDate;
         !date.isAfter(today);
         date = date.plusDays(1)) {

        // 평일 중 약 60%의 확률로 교통비 생성
        if (date.getDayOfWeek().getValue() <= 5
                && random.nextInt(100) < 60) {

            result.add(new MockTransactionResponse(
                    BigDecimal.valueOf(
                            random.nextInt(15, 41) * 100L
                    ),
                    "EXPENSE",
                    "교통",
                    "대중교통",
                    date
            ));
        }
    }

    // 3. 월급과 추가 수입, 정기 지출 생성
    for (LocalDate month = startDate.withDayOfMonth(1);
         !month.isAfter(today);
         month = month.plusMonths(1)) {

        // 매월 25일 월급
        LocalDate salaryDate = month.withDayOfMonth(25);

        if (!salaryDate.isBefore(startDate)
                && !salaryDate.isAfter(today)) {

            long salary = 2500000L
                    + random.nextInt(-50000, 50001);

            result.add(new MockTransactionResponse(
                    BigDecimal.valueOf(salary),
                    "INCOME",
                    "급여",
                    "ABC회사",
                    salaryDate
            ));
        }

        // 비정기적 추가 수입
        LocalDate extraDate = month.withDayOfMonth(
                random.nextInt(1, 21)
        );

        if (!extraDate.isBefore(startDate)
                && !extraDate.isAfter(today)
                && random.nextBoolean()) {

            String[] incomeNames = {
                    "중고 거래", "아르바이트", "환급금"
            };

            result.add(new MockTransactionResponse(
                    BigDecimal.valueOf(
                            random.nextInt(30, 201) * 1000L
                    ),
                    "INCOME",
                    "기타수입",
                    incomeNames[random.nextInt(3)],
                    extraDate
            ));
        }

        // 매월 10일 대출 이자
        LocalDate loanDate = month.withDayOfMonth(10);

        if (!loanDate.isBefore(startDate)
                && !loanDate.isAfter(today)) {

            result.add(new MockTransactionResponse(
                    BigDecimal.valueOf(150000),
                    "EXPENSE",
                    "금융",
                    "대출 이자",
                    loanDate
            ));
        }

        // 매월 15일 통신비
        LocalDate phoneDate = month.withDayOfMonth(15);

        if (!phoneDate.isBefore(startDate)
                && !phoneDate.isAfter(today)) {

            result.add(new MockTransactionResponse(
                    BigDecimal.valueOf(55000),
                    "EXPENSE",
                    "통신",
                    "휴대폰 요금",
                    phoneDate
            ));
        }
    }

    // 4. 구독 결제 데이터 생성
    result.addAll(generateSubscriptionData(startDate, today));

    // 5. 날짜순 정렬
    return result.stream()
            .sorted((a, b) ->
                    a.transactionDate()
                            .compareTo(b.transactionDate()))
            .toList();
}

    
    private List<MockTransactionResponse> generateSubscriptionData(
            LocalDate startDate,
            LocalDate today
    ) {
        List<MockTransactionResponse> subscriptions = new ArrayList<>();

        // 서비스 이름과 월 결제금액
        String[] services = {
                "넷플릭스",
                "유튜브 프리미엄",
                "티빙",
                "디즈니+",
                "뮤직박스"
        };

        long[] prices = {
                13500,
                14900,
                13500,
                9900,
                7900
        };

        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int serviceIndex = 0; serviceIndex < services.length; serviceIndex++) {

            // 서비스별 결제 기준일을 다르게 설정
            int baseDay = 5 + serviceIndex * 4;

            LocalDate month = startDate.withDayOfMonth(1);

            while (!month.isAfter(today)) {

                // 기준일에서 ±2일 변동
                int dayOffset = random.nextInt(-2, 3);

                LocalDate paymentDate = month
                        .withDayOfMonth(baseDay)
                        .plusDays(dayOffset);

                // 결제금액 ±500원 변동
                long amount = prices[serviceIndex]
                        + random.nextInt(-500, 501);

                if (!paymentDate.isBefore(startDate)
                        && !paymentDate.isAfter(today)) {

                    subscriptions.add(new MockTransactionResponse(
                            BigDecimal.valueOf(amount),
                            "EXPENSE",
                            "구독",
                            services[serviceIndex],
                            paymentDate
                    ));
                }


                month = month.plusMonths(1);
            }
        }

        return subscriptions;
    }

}
