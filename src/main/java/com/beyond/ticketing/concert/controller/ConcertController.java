package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.service.ConcertService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/concerts")
public class ConcertController {
    private final ConcertService concertService;

    @Autowired
    public ConcertController(ConcertService concertService) {
        this.concertService = concertService;
    }

    /* ******************* COMMON ******************* */
    // 공연목록
    @GetMapping("")
    public ResponseEntity<?> findAll(Pageable pageable, ConcertListDto dto){
        Page<ConcertListDto> concertResDtoList = concertService.findAll(pageable, dto);
        return ResponseEntity.status(HttpStatus.OK).body(concertResDtoList);
    }

    /* ******************* ORGANIZER ******************* */
    // 공연 등록
    @PostMapping("/create")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> create(
            @AuthenticationPrincipal String principal,
            @Valid @RequestBody ConcertOrganizerCreateDto dto
    ) {
        concertService.save(principal, dto);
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
        concertService.update(principal, concertId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    // 공연 목록조회
    @GetMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ConcertOrganizerListDto>> getMyConcerts(
            @AuthenticationPrincipal String principal
    ) {
        List<ConcertOrganizerListDto> concerts = concertService.getMyConcerts(principal);
        return ResponseEntity.ok(concerts);
    }

    // 공연 상세조회
    @GetMapping("/{concertId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertOrganizerDetailDto> getDetail(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        ConcertOrganizerDetailDto dto = concertService.getDetail(principal, concertId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 공연 게시
    @PostMapping("/{concertId}/publish")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> publish(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        concertService.publish(principal, concertId);
        return ResponseEntity.ok().build();
    }

    // 공연 판매 요약
    @GetMapping("/{concertId}/stats")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertStatsDto> getStats(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        ConcertStatsDto stats = concertService.getStats(principal, concertId);
        return ResponseEntity.ok(stats);
    }
}
