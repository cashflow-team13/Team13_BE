
package com.cashflow.backend.cardproduct;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cashflow.backend.cardcrawler.CardCrawlerService.CrawlResult;
import com.cashflow.backend.cardproductbenefit.CardBenefitExtractionService;

@Service
public class CardProductImportService {

    private final CardProductRepository repository;
    private final CardBenefitExtractionService extractionService;

    public CardProductImportService(
            CardProductRepository repository,
            CardBenefitExtractionService extractionService
    ) {
        this.repository = repository;
        this.extractionService = extractionService;
    }

    @Transactional
    public SaveStatus save(CrawlResult result) {

        if (!result.success()
                || result.benefitText() == null
                || result.benefitText().isBlank()) {

            return SaveStatus.SKIPPED;
        }

    CardProduct product;

    if ("신한카드".equals(result.cardCompany())) {

        product = repository
            .findFirstBySourceUrl(result.sourceUrl())
            .orElseGet(() -> repository
                .findByCardCompanyAndCardName(
                    result.cardCompany(),
                    result.cardName()
                )
                .orElse(null)
            );

    } else {

        product = repository
            .findByCardCompanyAndCardName(
                result.cardCompany(),
                result.cardName()
            )
            .orElse(null);
    }

        boolean created = product == null;

        if (created) {
            product = new CardProduct(
                result.cardCompany(),
                result.cardName(),
                result.cardType(),
                result.sourceUrl()
            );
        }

        boolean changed = product.updateCollectedData(
            result.cardType(),
            result.sourceUrl(),
            result.benefitText(),
            result.collectedAt()
        );

        CardProduct saved = repository.save(product);

        extractionService.extractAndSave(saved);

        if (created) {
            return SaveStatus.CREATED;
        }

        return changed
            ? SaveStatus.UPDATED
            : SaveStatus.UNCHANGED;
    }

    public enum SaveStatus {
        CREATED,
        UPDATED,
        UNCHANGED,
        SKIPPED
    }
}
