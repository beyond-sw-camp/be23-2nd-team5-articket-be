package com.beyond.ticketing.performer.controller;

import com.beyond.ticketing.performer.dtos.PerformerCastingCreateDto;
import com.beyond.ticketing.performer.dtos.PerformerCastingResDto;
import com.beyond.ticketing.performer.dtos.PerformerCastingUpdateDto;
import com.beyond.ticketing.performer.service.PerformerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/schedules")
public class PerformerCastingController {
    private final PerformerService performerService;

    @Autowired
    public PerformerCastingController(PerformerService performerService) {
        this.performerService = performerService;
    }

    /* ******************* COMMON ******************* */
    // 회차 출연진 조회
    @GetMapping("/{scheduleId}/performers")
    public ResponseEntity<List<PerformerCastingResDto>> findCastings(@PathVariable Long scheduleId) {
        List<PerformerCastingResDto> castings = performerService.findCastingsByScheduleId(scheduleId);
        return ResponseEntity.ok(castings);
    }

    // 특정 공연자 캐스팅 상세 조회
    @GetMapping("/{scheduleId}/performers/{performerId}")
    public ResponseEntity<List<PerformerCastingResDto>> findCastingDetail(
            @PathVariable Long scheduleId,
            @PathVariable Long performerId) {
        List<PerformerCastingResDto> castings = performerService.findCastingDetail(scheduleId, performerId);
        return ResponseEntity.ok(castings);
    }

    /* ******************* ORGANIZER / ADMIN ******************* */
    // 회차 출연진 추가
    @PostMapping("/organizer/{scheduleId}/performers")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Long> addCasting(
            @PathVariable Long scheduleId,
            @RequestBody @Valid PerformerCastingCreateDto dto) {
        Long id = performerService.addCasting(scheduleId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

    // 캐스팅 수정
    @PutMapping("/organizer/{scheduleId}/performers/{performerId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Void> updateCasting(
            @PathVariable Long scheduleId,
            @PathVariable Long performerId,
            @RequestBody @Valid PerformerCastingUpdateDto dto) {
        performerService.updateCasting(scheduleId, performerId, dto);
        return ResponseEntity.ok().build();
    }

    // 회차 출연진 삭제
    @DeleteMapping("/organizer/{scheduleId}/performers/{performerId}")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<Void> deleteCasting(
            @PathVariable Long scheduleId,
            @PathVariable Long performerId) {
        performerService.deleteCasting(scheduleId, performerId);
        return ResponseEntity.ok().build();
    }
}
