package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertMainCastCreateDto;
import com.beyond.ticketing.concert.dtos.ConcertMainCastResDto;
import com.beyond.ticketing.concert.dtos.ConcertMainCastUpdateDto;
import com.beyond.ticketing.performer.service.PerformerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 공연 레벨 메인 캐스트 관리 컨트롤러.
 *
 * 하이브리드 캐스팅 구조:
 *  - Main Cast (공연 레벨, 이 컨트롤러): 검색·추천·공연 상세 아티스트 목록에 사용
 *  - Daily Cast (회차 레벨, PerformerCastingController): 예매 시 특정 날짜 캐스팅 확인에 사용
 */
@RestController
@RequestMapping("/concerts")
@RequiredArgsConstructor
public class ConcertMainCastController {

    private final PerformerService performerService;

    /* ─── PUBLIC ──────────────────────────────────────────────────────────── */

    /**
     * 공연 상세 페이지 - 이 공연의 전체 출연진 조회 (Main Cast).
     * "이 공연에는 조승우, 홍광호가 출연합니다" 섹션에 사용.
     */
    @GetMapping("/{concertId}/performers")
    public ResponseEntity<List<ConcertMainCastResDto>> getMainCast(@PathVariable Long concertId) {
        return ResponseEntity.ok(performerService.findMainCastByConcertId(concertId));
    }

    /* ─── ORGANIZER / ADMIN ───────────────────────────────────────────────── */

    /**
     * 공연 메인 캐스트 추가.
     * 공연을 생성/편집할 때 출연 아티스트를 공연 레벨에 등록.
     */
    @PostMapping("/organizer/{concertId}/performers")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Long> addMainCast(
            @PathVariable Long concertId,
            @RequestBody @Valid ConcertMainCastCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(performerService.addMainCast(concertId, dto));
    }

    /**
     * 공연 메인 캐스트 역할명 수정 (예: "주연" → "특별출연").
     */
    @PutMapping("/organizer/{concertId}/performers/{performerId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Void> updateMainCast(
            @PathVariable Long concertId,
            @PathVariable Long performerId,
            @RequestBody ConcertMainCastUpdateDto dto) {
        performerService.updateMainCast(concertId, performerId, dto);
        return ResponseEntity.ok().build();
    }

    /**
     * 공연 메인 캐스트 삭제.
     */
    @DeleteMapping("/organizer/{concertId}/performers/{performerId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Void> deleteMainCast(
            @PathVariable Long concertId,
            @PathVariable Long performerId) {
        performerService.deleteMainCast(concertId, performerId);
        return ResponseEntity.ok().build();
    }
}