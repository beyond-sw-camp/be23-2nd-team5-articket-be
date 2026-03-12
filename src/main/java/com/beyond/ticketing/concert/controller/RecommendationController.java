package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.InterestConcertResDto;
import com.beyond.ticketing.concert.dtos.RecommendationKeywordResDto;
import com.beyond.ticketing.concert.dtos.RecommendationSectionResDto;
import com.beyond.ticketing.concert.service.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

    /**
     * 나의 공연 비서 - 공연 중심(Concert-centric) 관심 목록.
     *
     * 변경 전: 회차 단위 카드 (같은 공연이 n회차 = n개 카드)
     * 변경 후: 공연 단위 카드 1개 + "내가 팔로우한 [아티스트명] 출연" 태그
     *          상세 페이지에서 원하는 회차 및 캐스팅을 선택.
     *
     * 인증 필요 (개인화 데이터). 미인증 시 빈 페이지 반환.
     */
    @GetMapping("/interest-concerts")
    public ResponseEntity<Page<InterestConcertResDto>> getInterestConcerts(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(recommendationService.getInterestConcerts(email, pageable));
    }
}
