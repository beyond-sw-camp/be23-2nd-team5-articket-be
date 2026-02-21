package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.service.ConcertOrganizerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/organizer/concerts")
public class ConcertOrganizerController {
    private final ConcertOrganizerService concertOrganizerService;

    @Autowired
    public ConcertOrganizerController(ConcertOrganizerService concertOrganizerService) {
        this.concertOrganizerService = concertOrganizerService;
    }

    // 공연 등록
    @PostMapping("/create")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> create(
            @AuthenticationPrincipal String principal,
            @Valid @RequestBody ConcertOrganizerCreateDto dto
    ) {
        concertOrganizerService.save(principal, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(null);
    }

    // 공연 수정
    @PutMapping("/{concertId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> update(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId,
            @Valid @RequestBody ConcertOrganizerUpdateDto dto
    ) {
        concertOrganizerService.update(principal, concertId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    // 공연 목록조회
    @GetMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ConcertOrganizerListDto>> getMyConcerts(
            @AuthenticationPrincipal String principal
    ) {
        List<ConcertOrganizerListDto> concerts = concertOrganizerService.getMyConcerts(principal);
        return ResponseEntity.ok(concerts);
    }

    // 공연 상세조회
    @GetMapping("/{concertId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertOrganizerDetailDto> getDetail(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        ConcertOrganizerDetailDto dto = concertOrganizerService.getDetail(principal, concertId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 공연 게시
    @PostMapping("/{concertId}/publish")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> publish(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        concertOrganizerService.publish(principal, concertId);
        return ResponseEntity.ok().build();
    }

    // 공연 판매 요약
    @GetMapping("/{concertId}/stats")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertStatsDto> getStats(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        ConcertStatsDto stats = concertOrganizerService.getStats(principal, concertId);
        return ResponseEntity.ok(stats);
    }

}
