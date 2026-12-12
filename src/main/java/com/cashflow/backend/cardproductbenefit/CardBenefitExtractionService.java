
package com.cashflow.backend.cardproductbenefit;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cashflow.backend.cardproduct.CardProduct;

@Service
public class CardBenefitExtractionService {

    private final CardBenefitParser parser;
    private final com.cashflow.backend.cardproduct.CardProductRepository products;
    private final CardProductBenefitRepository repository;

    public CardBenefitExtractionService(
            CardBenefitParser parser,
            CardProductBenefitRepository repository,
            com.cashflow.backend.cardproduct.CardProductRepository products
    ) {
        this.parser = parser;
        this.repository = repository;
        this.products = products;
    }

    @Transactional
    public int extractAndSave(CardProduct product) {

        CardProduct locked = products.lockById(product.getId()).orElseThrow();
        List<CardBenefitParser.ParsedBenefit> parsed =
            parser.parse(locked.getBenefitText());

        List<CardProductBenefit> existing =
            repository.findByCardProductId(product.getId());

        // 기존 자동 추출 후보만 제거
        // 수동 등록하거나 검증한 데이터는 유지
        List<CardProductBenefit> oldCandidates =
            existing.stream()
                .filter(b -> "PENDING".equals(
                    b.getVerificationStatus()
                ))
                .toList();

        if (parsed.isEmpty()) return 0;
        repository.deleteAll(oldCandidates);
        repository.flush();

        List<CardProductBenefit> benefits =
            parsed.stream()
                .map(item -> {

                    CardProductBenefit benefit =
                        new CardProductBenefit(
                            locked,
                            item.category(),
                            item.benefitType(),
                            item.benefitRate(),
                            null,
                            null,
                            null,
                            null,
                            null
                        );

                    benefit.markCandidate(item.evidence());

                    return benefit;
                })
                .toList();

        repository.saveAll(benefits);

        return benefits.size();
    }
}
