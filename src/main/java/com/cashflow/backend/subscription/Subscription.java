
package com.cashflow.backend.subscription;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.cashflow.backend.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "subscriptions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 구독 서비스 이름
    @Column(nullable = false)
    private String serviceName;

    // 정기 결제 금액
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    // 다음 결제 예정일
    private LocalDate nextPaymentDate;

    // 결제 주기 (MONTHLY / YEARLY)
    @Column(nullable = false)
    private String billingCycle;

    // 구독 서비스를 이용하는 사용자
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public Subscription(String serviceName, BigDecimal price,
                        LocalDate nextPaymentDate, String billingCycle,
                        User user) {
        this.serviceName = serviceName;
        this.price = price;
        this.nextPaymentDate = nextPaymentDate;
        this.billingCycle = billingCycle;
        this.user = user;
    }

    public void update(
            BigDecimal price,
            LocalDate nextPaymentDate,
            String billingCycle
    ) {
        this.price = price;
        this.nextPaymentDate = nextPaymentDate;
        this.billingCycle = billingCycle;
    }

}
