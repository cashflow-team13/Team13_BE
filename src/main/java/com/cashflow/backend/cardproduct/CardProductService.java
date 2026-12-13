
package com.cashflow.backend.cardproduct;

import com.cashflow.backend.cardproduct.dto.CardProductRequestDto;
import com.cashflow.backend.cardproduct.dto.CardProductResponseDto;
import com.cashflow.backend.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CardProductService {

    private final CardProductRepository cardProductRepository;

    // 1. 카드 상품 등록
    @Transactional
    public CardProductResponseDto createCardProduct(
            CardProductRequestDto request) {

        CardProduct cardProduct = new CardProduct(
                request.getCardCompany(),
                request.getCardName(),
                request.getCardType(),
                request.getSourceUrl()
        );

        CardProduct saved = cardProductRepository.save(cardProduct);

        return toResponseDto(saved);
    }

    // 2. 카드 상품 한 개 조회
    @Transactional(readOnly = true)
    public CardProductResponseDto getCardProduct(Long id) {

        CardProduct cardProduct = cardProductRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "카드 상품을 찾을 수 없습니다."));

        return toResponseDto(cardProduct);
    }

    // 3. 카드 상품 전체 조회
    @Transactional(readOnly = true)
    public List<CardProductResponseDto> getAllCardProducts() {

        return cardProductRepository.findAll()
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    // 4. 카드 상품 수정
    @Transactional
    public CardProductResponseDto updateCardProduct(
            Long id,
            CardProductRequestDto request) {

        CardProduct cardProduct = cardProductRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "카드 상품을 찾을 수 없습니다."));

        cardProduct.updateBasicInfo(
                request.getCardCompany(),
                request.getCardName(),
                request.getCardType(),
                request.getSourceUrl()
        );

        return toResponseDto(cardProduct);
    }

    // 5. 카드 상품 삭제
    @Transactional
    public void deleteCardProduct(Long id) {

        CardProduct cardProduct = cardProductRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "카드 상품을 찾을 수 없습니다."));

        cardProductRepository.delete(cardProduct);
    }

    // Entity를 ResponseDto로 변환
    private CardProductResponseDto toResponseDto(
            CardProduct cardProduct) {

        return new CardProductResponseDto(
                cardProduct.getId(),
                cardProduct.getCardCompany(),
                cardProduct.getCardName(),
                cardProduct.getCardType(),
                cardProduct.getSourceUrl(),
                cardProduct.getBenefitText(),
                cardProduct.getLastCollectedAt(),
                cardProduct.getLastChangedAt(),
                cardProduct.getLastVerifiedAt(),
                cardProduct.getVerificationStatus()
        );
    }
}
