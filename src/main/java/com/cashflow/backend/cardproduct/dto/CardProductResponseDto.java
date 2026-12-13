
package com.cashflow.backend.cardproduct.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CardProductResponseDto {

    private Long id;

    private String cardCompany;

    private String cardName;

    private String cardType;

    private String sourceUrl;

    private String benefitText;

    private LocalDateTime lastCollectedAt;

    private LocalDateTime lastChangedAt;

    private LocalDateTime lastVerifiedAt;

    private String verificationStatus;
}
