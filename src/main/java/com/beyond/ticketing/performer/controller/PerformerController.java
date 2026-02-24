package com.beyond.ticketing.performer.controller;

import com.beyond.ticketing.performer.dtos.*;
import com.beyond.ticketing.performer.service.PerformerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 공연자(Performer) 관리 컨트롤러
 *
 * 권한 정보:
 * - COMMON: 모든 사용자 (공연자 조회)
 * - MEMBER: 로그인한 회원 (좋아요 기능)
 * - ORGANIZER/ADMIN: 주최자 및 관리자 (공연자 등록)
 */
@RestController
@RequestMapping("/performers")
public class PerformerController {
    private final PerformerService performerService;

    @Autowired
    public PerformerController(PerformerService performerService) {
        this.performerService = performerService;
    }

    /* ******************* ORGANIZER / ADMIN ******************* */
    // 공연자 등록
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Long> create(@ModelAttribute @Valid PerformerCreateDto dto) {
        Long id = performerService.save(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

    /* ******************* COMMON (SEARCH & EXPLORE) ******************* */
    // 공연자 목록 조회 (검색/페이징)
    @GetMapping("")
    public ResponseEntity<Page<PerformerListDto>> findAll(
            @RequestParam(required = false) String name,
            Pageable pageable) {
        Page<PerformerListDto> performers = performerService.findAll(name, pageable);
        return ResponseEntity.ok(performers);
    }

    // 공연자 상세 조회
    @GetMapping("/{performerId}")
    public ResponseEntity<PerformerDetailDto> getDetail(@PathVariable Long performerId) {
        PerformerDetailDto dto = performerService.findById(performerId);
        return ResponseEntity.ok(dto);
    }

    // 공연자가 출연하는 공연 목록 조회
    @GetMapping("/{performerId}/concerts")
    public ResponseEntity<List<PerformerConcertDto>> getConcerts(@PathVariable Long performerId) {
        List<PerformerConcertDto> concerts = performerService.findConcertsByPerformerId(performerId);
        return ResponseEntity.ok(concerts);
    }

    // 공연자가 출연하는 회차 목록 조회
    @GetMapping("/{performerId}/schedules")
    public ResponseEntity<List<PerformerScheduleDto>> getSchedules(@PathVariable Long performerId) {
        List<PerformerScheduleDto> schedules = performerService.findSchedulesByPerformerId(performerId);
        return ResponseEntity.ok(schedules);
    }

    /* ******************* MEMBER (LIKES) ******************* */
    // 공연자 좋아요
    @PostMapping("/like")
    public ResponseEntity<Void> like(@RequestParam Long id) {
        performerService.like(id);
        return ResponseEntity.ok().build();
    }

    // 공연자 좋아요 취소
    @DeleteMapping("/deleteLike")
    public ResponseEntity<Void> deleteLike(@RequestParam Long id) {
        performerService.deleteLike(id);
        return ResponseEntity.ok().build();
    }

    // 공연자멤버 좋아요 전체조회
    @GetMapping("/likeList")
    public ResponseEntity<List<PerformerMemberListDto>> likeList() {
        List<PerformerMemberListDto> likeList = performerService.likeList();
        return ResponseEntity.ok(likeList);
    }
}
