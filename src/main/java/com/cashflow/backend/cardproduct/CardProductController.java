
package com.cashflow.backend.cardproduct;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/card-products")
public class CardProductController {

    private final CardProductRepository repository;

    public CardProductController(
            CardProductRepository repository
    ) {
        this.repository = repository;
    }

    @GetMapping
    public List<CardSummary> getCards() {

        return repository.findAll()
            .stream()
            .map(card -> new CardSummary(
                card.getId(),
                card.getCardCompany(),
                card.getCardName(),
                card.getCardType(),
                card.getSourceUrl(),
                card.getLastCollectedAt(),
                card.getVerificationStatus()
            ))
            .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<CardProduct> getCard(
            @PathVariable Long id
    ) {
        return repository.findById(id)
            .map(ResponseEntity::ok)
            .orElseGet(() ->
                ResponseEntity.notFound().build()
            );
    }

    public record CardSummary(
        Long id,
        String cardCompany,
        String cardName,
        String cardType,
        String sourceUrl,
        LocalDateTime lastCollectedAt,
        String verificationStatus
    ) {}
}
