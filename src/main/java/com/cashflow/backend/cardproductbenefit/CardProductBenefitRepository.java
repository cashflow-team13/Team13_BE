package com.cashflow.backend.cardproductbenefit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CardProductBenefitRepository
        extends JpaRepository<CardProductBenefit, Long> {

    List<CardProductBenefit> findByCardProductId(
            Long cardProductId
    );

    void deleteByCardProductId(Long cardProductId);
}
