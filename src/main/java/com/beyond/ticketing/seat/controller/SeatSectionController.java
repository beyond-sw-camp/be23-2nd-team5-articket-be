package com.beyond.ticketing.seat.controller;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionResDto;
import com.beyond.ticketing.seat.service.SeatMapService;
import com.beyond.ticketing.seat.service.SeatSectionService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/seat-sections/")
public class SeatSectionController {

    private final SeatSectionService seatSectionService;

    @Autowired
    public SeatSectionController(SeatSectionService seatSectionService) {
        this.seatSectionService = seatSectionService;
    }

    /**
     * 특정 배치도의 모든 섹션 조회
     */
    @GetMapping("/admin/{seatMapId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> findSections(@PathVariable Long seatMapId) {
        List<SeatSection> sections = seatSectionService.findSectionsBySeatMapId(seatMapId);
        List<SeatSectionResDto> sectionDtos = sections.stream()
                .map(SeatSectionResDto::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.status(HttpStatus.OK).body(sectionDtos);
    }

    /**
     * 섹션 수정
     * 섹션 정보 수정 시 기존 좌석 정의는 삭제되고 새로 생성됨
     */
    @PutMapping("/admin/update/{sectionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateSection(
            @PathVariable Long sectionId,
            @RequestBody @Valid SeatSectionCreateDto sectionDto) {
        SeatSection section = seatSectionService.updateSection(sectionId, sectionDto);
        return ResponseEntity.status(HttpStatus.OK).body(SeatSectionResDto.fromEntity(section));
    }

    /**
     * 섹션 삭제
     * 연관된 좌석 정의도 함께 삭제됨
     */
    @DeleteMapping("/admin/{sectionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteSection(@PathVariable Long sectionId) {
        seatSectionService.deleteSection(sectionId);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

}
