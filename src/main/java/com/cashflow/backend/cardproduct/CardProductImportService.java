
package com.cashflow.backend.cardproduct;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cashflow.backend.cardcrawler.CardCrawlerService.CrawlResult;
import com.cashflow.backend.cardproductbenefit.CardBenefitExtractionService;

import java.util.Optional;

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

        if (result == null
                || !result.success()
                || result.benefitText() == null
                || result.benefitText().isBlank()) {

            return SaveStatus.SKIPPED;
        }

        // 기존 카드 상품 검색
        Optional<CardProduct> existing = Optional.empty();

        // 출처 URL 우선 검색
        if (result.sourceUrl() != null
                && !result.sourceUrl().isBlank()) {

            existing = repository.findFirstBySourceUrl(
                    result.sourceUrl()
            );
        }

        // URL로 찾지 못하면 카드사와 카드명으로 검색
        if (existing.isEmpty()) {
            existing = repository.findByCardCompanyAndCardName(
                    result.cardCompany(),
                    result.cardName()
            );
        }

        CardProduct product = existing.orElse(null);

        boolean created = product == null;

        // 신규 카드 상품 등록
        if (created) {
            product = new CardProduct(
                    result.cardCompany(),
                    result.cardName(),
                    result.cardType(),
                    result.sourceUrl()
            );
        }

        // 크롤링 데이터 갱신
        boolean changed = product.updateCollectedData(
                result.cardType(),
                result.sourceUrl(),
                result.benefitText(),
                result.collectedAt()
        );

        CardProduct saved = repository.save(product);

        // 카드 혜택 추출 및 저장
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
