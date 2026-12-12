package com.cashflow.backend.cardrecommendation;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/card-recommendations")
public class CardRecommendationController {

    private final CardRecommendationService service;

    public CardRecommendationController(
            CardRecommendationService service
    ) {
        this.service = service;
    }

    @GetMapping("/user/{userId}")
    public CardRecommendationResponse recommend(
            @PathVariable Long userId
    ) {
        return service.recommend(userId);
    }
}