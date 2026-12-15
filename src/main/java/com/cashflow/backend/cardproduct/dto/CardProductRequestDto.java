
package com.cashflow.backend.cardproduct.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CardProductRequestDto {

    @NotBlank(message = "카드사는 필수 입력 항목입니다.")
    private String cardCompany;

    @NotBlank(message = "카드 이름은 필수 입력 항목입니다.")
    private String cardName;

    @NotBlank(message = "카드 종류는 필수 입력 항목입니다.")
    private String cardType;

    private String sourceUrl;
}
