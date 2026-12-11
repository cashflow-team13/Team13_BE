
package com.cashflow.backend.cardproductbenefit;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cashflow.backend.cardproduct.CardProduct;

@Service
public class CardBenefitExtractionService {

    private final CardBenefitParser parser;
    private final CardProductBenefitRepository repository;

    public CardBenefitExtractionService(
            CardBenefitParser parser,
            CardProductBenefitRepository repository
    ) {
        this.parser = parser;
        this.repository = repository;
    }

    @Transactional
    public int extractAndSave(CardProduct product) {

        List<CardBenefitParser.ParsedBenefit> parsed =
            parser.parse(product.getBenefitText());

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

        repository.deleteAll(oldCandidates);

        List<CardProductBenefit> benefits =
            parsed.stream()
                .map(item -> {

                    CardProductBenefit benefit =
                        new CardProductBenefit(
                            product,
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
