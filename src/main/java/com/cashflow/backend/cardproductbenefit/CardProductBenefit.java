
package com.cashflow.backend.cardproductbenefit;

import java.math.BigDecimal;

import com.cashflow.backend.cardproduct.CardProduct;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "card_product_benefits")
public class CardProductBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_product_id", nullable = false)
    private CardProduct cardProduct;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String benefitType;

    @Column(precision = 12, scale = 4)
    private BigDecimal benefitRate;

    @Column(precision = 15, scale = 2)
    private BigDecimal benefitLimit;

    @Column(precision = 15, scale = 2)
    private BigDecimal minimumSpending;

    @Column(precision = 15, scale = 2)
    private BigDecimal minimumAmount;

    @Column(length = 30)
    private String verificationStatus;

    @Column(length = 2000)
    private String evidence;

    private String merchantName;

    private String channel;

    public CardProductBenefit(
            CardProduct cardProduct,
            String category,
            String benefitType,
            BigDecimal benefitRate,
            BigDecimal benefitLimit,
            BigDecimal minimumSpending,
            BigDecimal minimumAmount,
            String merchantName,
            String channel
    ) {
        this.cardProduct = cardProduct;
        this.category = category;
        this.benefitType = benefitType;
        this.benefitRate = benefitRate;
        this.benefitLimit = benefitLimit;
        this.minimumSpending = minimumSpending;
        this.minimumAmount = minimumAmount;
        this.merchantName = merchantName;
        this.channel = channel;
    }

    public void markCandidate(String evidence) {
        this.verificationStatus = "PENDING";
        this.evidence = evidence;
    }
}
