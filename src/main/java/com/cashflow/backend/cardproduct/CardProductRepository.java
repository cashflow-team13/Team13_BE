
package com.cashflow.backend.cardproduct;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CardProductRepository
        extends JpaRepository<CardProduct, Long> {

    Optional<CardProduct> findByCardCompanyAndCardName(
            String cardCompany,
            String cardName
    );

    Optional<CardProduct> findFirstBySourceUrl(
            String sourceUrl
    );

    long countByCardCompany(String cardCompany);
}
