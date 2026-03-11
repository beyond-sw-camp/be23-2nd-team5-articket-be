package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.service.UserConcertService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user-concerts")
public class UserConcertController {
    private final UserConcertService userConcertService;

    @Autowired
    public UserConcertController(UserConcertService userConcertService) {
        this.userConcertService = userConcertService;
    }

    // 1. 관심공연 추가/좋아요 토글
    @PostMapping("/{concertId}/like")
    public ResponseEntity<Map<String, Boolean>> toggleLike(
            @AuthenticationPrincipal String email,
            @PathVariable Long concertId) {
        boolean isLiked = userConcertService.toggleLike(email, concertId);
        return ResponseEntity.ok(Map.of("isLiked", isLiked));
    }

    // 내가 좋아요한 공연 목록 조회
    @GetMapping("/likes")
    public ResponseEntity<Page<LikedConcertResDto>> getLikedConcerts(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<LikedConcertResDto> response = userConcertService.getLikedConcerts(email, pageable);
        return ResponseEntity.ok(response);
    }

    // 2. 평점+후기 작성 (관람완료)
    @PutMapping("/{concertId}/review")
    public ResponseEntity<Map<String, Object>> updateReview(
            @AuthenticationPrincipal String email,
            @PathVariable Long concertId,
            @Valid @RequestBody ReviewCreateDto dto) {
        Map<String, Object> response = userConcertService.updateReview(email, concertId, dto);
        return ResponseEntity.ok(response);
    }

    // 3. 공연별 사용자 상호작용 조회
    @GetMapping("/{concertId}/user-interaction")
    public ResponseEntity<UserInteractionResDto> getUserInteraction(
            @AuthenticationPrincipal String email,
            @PathVariable Long concertId) {
        UserInteractionResDto response = userConcertService.getUserInteraction(email, concertId);
        return ResponseEntity.ok(response);
    }

    // 4. 공연별 통계 (평균평점/후기수/좋아요수)
    @GetMapping("/{concertId}/stats")
    public ResponseEntity<ConcertStatsResDto> getConcertStats(@PathVariable Long concertId) {
        ConcertStatsResDto response = userConcertService.getConcertStats(concertId);
        return ResponseEntity.ok(response);
    }

    // 5. 공연별 최신 후기 목록 (10개)
    @GetMapping("/{concertId}/reviews")
    public ResponseEntity<Page<ReviewResDto>> getReviews(
            @PathVariable Long concertId,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<ReviewResDto> response = userConcertService.getReviews(concertId, pageable);
        return ResponseEntity.ok(response);
    }

    // 6. 전체 베스트 후기 목록
    @GetMapping("/reviews/best")
    public ResponseEntity<Page<BestReviewResDto>> getBestReviews(
            @PageableDefault(size = 4, sort = "rating", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<BestReviewResDto> response = userConcertService.getBestReviews(pageable);
        return ResponseEntity.ok(response);
    }
}
