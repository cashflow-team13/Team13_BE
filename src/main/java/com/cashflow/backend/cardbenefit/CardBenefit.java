
package com.cashflow.backend.cardbenefit;

import com.cashflow.backend.cardproduct.CardProduct;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "card_benefits")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CardBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_product_id", nullable = false)
    private CardProduct cardProduct;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String benefitType;

    @Column(nullable = false)
    private BigDecimal benefitValue;

    public CardBenefit(
            CardProduct cardProduct,
            String category,
            String benefitType,
            BigDecimal benefitValue) {

        this.cardProduct = cardProduct;
        this.category = category;
        this.benefitType = benefitType;
        this.benefitValue = benefitValue;
    }

    public void update(
            String category,
            String benefitType,
            BigDecimal benefitValue) {

        this.category = category;
        this.benefitType = benefitType;
        this.benefitValue = benefitValue;
    }
}
