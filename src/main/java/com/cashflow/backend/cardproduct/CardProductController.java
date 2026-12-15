
package com.cashflow.backend.cardproduct;

import com.cashflow.backend.cardproduct.dto.CardProductRequestDto;
import com.cashflow.backend.cardproduct.dto.CardProductResponseDto;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/card-products")
@RequiredArgsConstructor
public class CardProductController {

    private final CardProductRepository repository;
    private final CardProductService cardProductService;

    // 1. 카드 상품 등록
    @PostMapping
    public ResponseEntity<CardProductResponseDto> createCardProduct(
            @Valid @RequestBody CardProductRequestDto request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cardProductService.createCardProduct(request));
    }

    // 2. 카드 상품 한 개 조회 (기존 팀원 기능 유지)
    @GetMapping("/{id}")
    public ResponseEntity<CardProduct> getCard(
            @PathVariable Long id) {

        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // 3. 카드 상품 전체 조회 (기존 팀원 기능 유지)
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

    // 4. 카드 상품 수정
    @PutMapping("/{id}")
    public ResponseEntity<CardProductResponseDto> updateCardProduct(
            @PathVariable Long id,
            @Valid @RequestBody CardProductRequestDto request) {

        return ResponseEntity.ok(
                cardProductService.updateCardProduct(id, request));
    }

    // 5. 카드 상품 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCardProduct(
            @PathVariable Long id) {

        cardProductService.deleteCardProduct(id);

        return ResponseEntity.noContent().build();
    }

    // 기존 팀원 조회 응답 구조 유지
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
