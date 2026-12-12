
package com.cashflow.backend.cardproduct;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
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

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String benefitText;

    private LocalDateTime lastCollectedAt;

    private LocalDateTime lastChangedAt;

    private LocalDateTime lastVerifiedAt;

    @Column(length = 30)
    private String verificationStatus;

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
        this.verificationStatus = "PENDING";
    }

    public boolean updateCollectedData(
            String cardType,
            String sourceUrl,
            String benefitText,
            LocalDateTime collectedAt
    ) {
        boolean changed =
            !Objects.equals(this.benefitText, benefitText)
            || !Objects.equals(this.cardType, cardType)
            || !Objects.equals(this.sourceUrl, sourceUrl);

        this.cardType = cardType;
        this.sourceUrl = sourceUrl;
        this.benefitText = benefitText;
        this.lastCollectedAt = collectedAt;

        if (changed) {
            this.lastChangedAt = collectedAt;
            this.lastVerifiedAt = null;
            this.verificationStatus = "PENDING";
        }

        return changed;
    }
}
