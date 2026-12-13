
package com.cashflow.backend.cardproduct;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface CardProductRepository
        extends JpaRepository<CardProduct, Long> {

    // 카드사와 카드명으로 상품 조회
    Optional<CardProduct> findByCardCompanyAndCardName(
            String cardCompany,
            String cardName
    );

    // 출처 URL로 카드 조회
    Optional<CardProduct> findFirstBySourceUrl(
            String sourceUrl
    );

    // 카드사별 상품 개수 조회
    long countByCardCompany(String cardCompany);

    // 동시 수정 방지를 위한 비관적 잠금
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from CardProduct p where p.id = :id")
    Optional<CardProduct> lockById(@Param("id") Long id);
}
