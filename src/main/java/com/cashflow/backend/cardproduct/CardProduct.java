
package com.cashflow.backend.cardproduct;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@Table(
    name = "card_products",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"card_company", "card_name"}
    )
)
public class CardProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_company", nullable = false)
    private String cardCompany;

    @Column(name = "card_name", nullable = false)
    private String cardName;

    @Column(nullable = false)
    private String cardType;

    @Column(length = 1000)
    private String sourceUrl;

    public CardProduct(
            String cardCompany,
            String cardName,
            String cardType,
            String sourceUrl
    ) {
        this.cardCompany = cardCompany;
        this.cardName = cardName;
        this.cardType = cardType;
        this.sourceUrl = sourceUrl;
    }
}
