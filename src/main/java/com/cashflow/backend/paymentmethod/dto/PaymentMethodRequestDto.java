
package com.cashflow.backend.paymentmethod.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
public class PaymentMethodRequestDto {

    @NotNull(message = "사용자 ID는 필수 입력 항목입니다.")
    private Long userId;

    @NotNull(message = "카드 상품 ID는 필수 입력 항목입니다.")
    private Long cardProductId;
}
