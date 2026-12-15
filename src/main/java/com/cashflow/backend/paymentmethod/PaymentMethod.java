
package com.cashflow.backend.paymentmethod;

import com.cashflow.backend.user.User;
import com.cashflow.backend.cardproduct.CardProduct;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payment_methods")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentMethod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_product_id", nullable = false)
    private CardProduct cardProduct;

    public PaymentMethod(User user, CardProduct cardProduct) {
        this.user = user;
        this.cardProduct = cardProduct;
    }

    public void update(CardProduct cardProduct) {
        this.cardProduct = cardProduct;
    }
}
