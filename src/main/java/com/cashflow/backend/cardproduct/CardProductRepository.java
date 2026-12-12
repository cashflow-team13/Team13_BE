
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
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select p from CardProduct p where p.id = :id")
    Optional<CardProduct> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}
