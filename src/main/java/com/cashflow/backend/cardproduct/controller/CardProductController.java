
package com.cashflow.backend.cardproduct.controller;

import com.cashflow.backend.cardproduct.CardProductService;
import com.cashflow.backend.cardproduct.dto.CardProductRequestDto;
import com.cashflow.backend.cardproduct.dto.CardProductResponseDto;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/card-products")
@RequiredArgsConstructor
public class CardProductController {

    private final CardProductService cardProductService;

    // 1. 카드 상품 등록
    @PostMapping
    public ResponseEntity<CardProductResponseDto> createCardProduct(
            @Valid @RequestBody CardProductRequestDto request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cardProductService.createCardProduct(request));
    }

    // 2. 카드 상품 한 개 조회
    @GetMapping("/{id}")
    public ResponseEntity<CardProductResponseDto> getCardProduct(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                cardProductService.getCardProduct(id));
    }

    // 3. 카드 상품 전체 조회
    @GetMapping
    public ResponseEntity<List<CardProductResponseDto>> getAllCardProducts() {

        return ResponseEntity.ok(
                cardProductService.getAllCardProducts());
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
}
