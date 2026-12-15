
package com.cashflow.backend.cardproduct;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.*;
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

    // 크롤링 데이터 갱신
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

    // 기존 수동 수정 기능 유지
    public void updateBasicInfo(
            String cardCompany,
            String cardName,
            String cardType,
            String sourceUrl
    ) {
        boolean changed =
                !Objects.equals(this.cardCompany, cardCompany)
                        || !Objects.equals(this.cardName, cardName)
                        || !Objects.equals(this.cardType, cardType)
                        || !Objects.equals(this.sourceUrl, sourceUrl);

        this.cardCompany = cardCompany;
        this.cardName = cardName;
        this.cardType = cardType;
        this.sourceUrl = sourceUrl;

        if (changed) {
            this.lastChangedAt = LocalDateTime.now();
            this.lastVerifiedAt = null;
            this.verificationStatus = "PENDING";
        }
    }
}
