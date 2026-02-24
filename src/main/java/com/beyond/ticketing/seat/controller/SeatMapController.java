package com.beyond.ticketing.seat.controller;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.dto.seatLayoutDto.VenueLayoutUpdateDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapCreateReqDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapCreateResDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapUpdateDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapWithSectionsCreateDto;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionResDto;
import com.beyond.ticketing.seat.service.SeatDefinitionService;
import com.beyond.ticketing.seat.service.SeatMapService;
import com.beyond.ticketing.seat.service.SeatSectionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/seat-maps")
public class SeatMapController {

    private final SeatMapService seatMapService;
    private final SeatSectionService seatSectionService;
    private final SeatDefinitionService seatDefinitionService;

    @Autowired
    public SeatMapController(SeatMapService seatMapService, SeatSectionService seatSectionService, SeatDefinitionService seatDefinitionService) {
        this.seatMapService = seatMapService;
        this.seatSectionService = seatSectionService;
        this.seatDefinitionService = seatDefinitionService;
    }

    /**
     * 배치도만 생성 (섹션 없이)
     * 나중에 섹션을 추가할 때 사용
     */
    @PostMapping("/admin/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@RequestBody @Valid SeatMapCreateReqDto reqDto) {
        SeatMapCreateResDto resDto = seatMapService.save(reqDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resDto);
    }

    /**
     * 배치도와 섹션들을 함께 생성 (핵심 메서드)
     * 프론트에서 섹션을 1개 or N개 선택해서 보내면,
     * 리스트 길이만큼 자동으로 생성됨
     * Request Body 예시:
     * {
     *   "venueId": 1,
     *   "name": "콘서트용 기본 레이아웃",
     *   "sections": [
     *     {
     *       "name": "VIP",
     *       "displayColor": "#FF5733",
     *       "rows": 5,
     *       "seatsPerRow": 10,
     *       "initialGrade": "VIP"
     *     },
     *     {
     *       "name": "A구역",
     *       "displayColor": "#33C3F0",
     *       "rows": 20,
     *       "seatsPerRow": 30,
     *       "initialGrade": "A"
     *     }
     *   ]
     * }
     * sections 배열에 1개만 들어오면 1개만 생성,
     * 여러 개 들어오면 여러 개 생성됨
     */
    @PostMapping("/admin/createWithSections")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> createWithSections(@RequestBody @Valid SeatMapWithSectionsCreateDto dto) {
        SeatMapCreateResDto resDto = seatMapService.saveWithSections(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resDto);
    }

    /**
     * 기존 배치도에 섹션 추가
     * 프론트에서 섹션 정보를 받아서 추가
     * 섹션 1개씩 추가하는 방식 (여러 개 추가하려면 여러 번 호출)
     */
    @PostMapping("/admin/{seatMapId}/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> addSection(@PathVariable Long seatMapId, @RequestBody @Valid SeatSectionCreateDto sectionDto) {
        SeatSection section = seatSectionService.createSection(seatMapId, sectionDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(SeatSectionResDto.fromEntity(section));
    }

    /**
     * 배치도 상세 조회 (섹션 정보 포함)
     */
    @GetMapping("/admin/{seatMapId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> findById(@PathVariable Long seatMapId) {
        SeatMap seatMap = seatMapService.findById(seatMapId);
        SeatMapCreateResDto dto = SeatMapCreateResDto.fromEntity(seatMap);

        // 응답 DTO 구성 (필요시 별도 DTO 생성 가능)
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    /**
     * 배치도 이름 수정
     * 좌석 행,열을 수정하려면 새 버전 배치도 작성 (기존에 생성된 좌석 개수와 안 맞게 됨)
     */
    @PatchMapping("/admin/updateName/{seatMapId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateName(@PathVariable Long seatMapId, @RequestBody @Valid SeatMapUpdateDto dto) {
        seatMapService.updateName(seatMapId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    /**
     * 배치도 상태 변경(DRAFT, PUBLISHED, ARCHIVED)
     */
    @PatchMapping("/admin/updateStatus/{seatMapId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateStatus(@PathVariable Long seatMapId, @RequestParam SeatMapStatus status) {
        seatMapService.updateStatus(seatMapId, status);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    /**
     * 주최자용
     * 좌석 등급 목록 조회 API (화면 렌더링용)
     */
    @GetMapping("/{seatMapId}/grades")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<String>> findGrades(@PathVariable Long seatMapId) {
        List<String> gradeList = seatDefinitionService.findDistinctGrades(seatMapId);
        return ResponseEntity.ok(gradeList);
    }

    // 레이아웃 업데이트 API
    @PatchMapping("/admin/{seatMapId}/layout")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateLayout(
            @PathVariable Long seatMapId,
            @RequestBody VenueLayoutUpdateDto layoutDto) {
        seatMapService.updateLayout(seatMapId, layoutDto);
        return ResponseEntity.ok().build();
    }
}
