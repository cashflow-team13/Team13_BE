package com.cashflow.backend.cardproduct;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CardProductRepository
        extends JpaRepository<CardProduct, Long> {

    Optional<CardProduct> findByCardCompanyAndCardName(
            String cardCompany,
            String cardName
    );
}
