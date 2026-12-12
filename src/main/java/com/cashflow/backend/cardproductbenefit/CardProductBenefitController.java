
package com.cashflow.backend.cardproductbenefit;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cashflow.backend.cardproduct.CardProduct;
import com.cashflow.backend.cardproduct.CardProductRepository;

@RestController
@RequestMapping("/api/card-product-benefits")
public class CardProductBenefitController {

    private final CardProductRepository productRepository;
    private final CardProductBenefitRepository benefitRepository;
    private final CardBenefitExtractionService extractionService;

    public CardProductBenefitController(
            CardProductRepository productRepository,
            CardProductBenefitRepository benefitRepository,
            CardBenefitExtractionService extractionService
    ) {
        this.productRepository = productRepository;
        this.benefitRepository = benefitRepository;
        this.extractionService = extractionService;
    }

    @PostMapping("/extract")
    public Map<String, Object> extract() {

        List<CardProduct> cards = productRepository.findAll();

        int totalBenefits = 0;
        int success = 0;
        int failed = 0;

        for (CardProduct card : cards) {

            try {
                totalBenefits +=
                    extractionService.extractAndSave(card);

                success++;

            } catch (Exception e) {
                failed++;
            }
        }

        return Map.of(
            "totalCards", cards.size(),
            "processedCards", success,
            "failedCards", failed,
            "extractedBenefits", totalBenefits
        );
    }

    @GetMapping("/card/{cardId}")
    public List<BenefitResponse> getBenefits(
            @PathVariable Long cardId
    ) {

        return benefitRepository
            .findByCardProductId(cardId)
            .stream()
            .map(b -> new BenefitResponse(
                b.getId(),
                b.getCategory(),
                b.getBenefitType(),
                b.getBenefitRate(),
                b.getBenefitLimit(),
                b.getMinimumSpending(),
                b.getVerificationStatus(),
                b.getEvidence()
            ))
            .toList();
    }

    public record BenefitResponse(
        Long id,
        String category,
        String benefitType,
        BigDecimal benefitRate,
        BigDecimal benefitLimit,
        BigDecimal minimumSpending,
        String verificationStatus,
        String evidence
    ) {}
}
