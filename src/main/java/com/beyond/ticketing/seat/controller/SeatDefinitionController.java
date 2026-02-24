package com.beyond.ticketing.seat.controller;


import com.beyond.ticketing.seat.dto.seatLayoutDto.SeatLayoutDto;
import com.beyond.ticketing.seat.dto.seatDefinitionDto.SeatDefinitionBulkGradeUpdateDto;
import com.beyond.ticketing.seat.dto.seatDefinitionDto.SeatDefinitionGradeUpdateDto;
import com.beyond.ticketing.seat.dto.seatDefinitionDto.SeatDefinitionResDto;
import com.beyond.ticketing.seat.service.SeatDefinitionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/seat-definitions")
public class SeatDefinitionController {

    private final SeatDefinitionService seatDefinitionService;

    @Autowired
    public SeatDefinitionController(SeatDefinitionService seatDefinitionService) {
        this.seatDefinitionService = seatDefinitionService;
    }

    /**
     * 특정 구역(섹션)의 모든 좌석 정의 조회
     * 관리자 좌석 그리드·등급 수정 화면에서 사용 (각 좌석의 rowNo, seatNo, gradeDefault 확인)
     */
    @GetMapping("/admin/sections/{sectionId}/definitions")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> findSeatDefinitionsBySection(@PathVariable Long sectionId) {
        List<SeatDefinitionResDto> list = seatDefinitionService.findBySectionId(sectionId);
        return ResponseEntity.status(HttpStatus.OK).body(list);
    }

    /**
     * 좌석 하나의 등급 수정
     * 같은 구역 안에서 좌석별로 VIP / R / S 등 다르게 설정할 때 사용
     */
    @PatchMapping("/admin/definitions/{definitionId}/grade")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateSeatDefinitionGrade(
            @PathVariable Long definitionId,
            @RequestBody @Valid SeatDefinitionGradeUpdateDto dto) {
        SeatDefinitionResDto result = seatDefinitionService.updateGrade(definitionId, dto.getGrade());
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    /**
     * 여러 좌석의 등급을 한 번에 수정 (일괄 변경)
     * Request Body: { "definitionIds": [1, 2, 3, ...], "grade": "VIP" }
     */
    @PatchMapping("/admin/sections/{sectionId}/definitions/grade")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateSeatDefinitionsGradeBulk(
            @PathVariable Long sectionId,
            @RequestBody @Valid SeatDefinitionBulkGradeUpdateDto dto) {
        int updated = seatDefinitionService.updateGradesBulk(dto.getDefinitionIds(), dto.getGrade());
        return ResponseEntity.status(HttpStatus.OK).body(new BulkGradeUpdateResult(updated));
    }

    // 좌석 구역 레이아웃 업데이트 API
    @PatchMapping("/admin/sections/{sectionId}/layout")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateSectionLayout(
            @PathVariable Long sectionId,
            @RequestBody List<SeatLayoutDto> layoutDtos) {
        seatDefinitionService.updateLayout(sectionId, layoutDtos);
        return ResponseEntity.ok().build();
    }

    @lombok.AllArgsConstructor
    @lombok.Getter
    private static class BulkGradeUpdateResult {
        private final int updatedCount;
    }
}
