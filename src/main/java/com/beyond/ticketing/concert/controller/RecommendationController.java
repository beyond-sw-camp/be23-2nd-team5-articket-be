package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.RecommendationKeywordResDto;
import com.beyond.ticketing.concert.dtos.RecommendationSectionResDto;
import com.beyond.ticketing.concert.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recommendations")
@RequiredArgsConstructor
public class RecommendationController {
    private final RecommendationService recommendationService;

    @GetMapping("/keywords")
    public ResponseEntity<RecommendationKeywordResDto> getKeywords(@AuthenticationPrincipal String email) {
        RecommendationKeywordResDto response = recommendationService.getRecommendationKeywords(email);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sections")
    public ResponseEntity<RecommendationSectionResDto> getSections(@AuthenticationPrincipal String email) {
        RecommendationSectionResDto response = recommendationService.getRecommendationSections(email);
        return ResponseEntity.ok(response);
    }
}
