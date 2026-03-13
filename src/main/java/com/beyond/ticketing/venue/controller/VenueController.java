package com.beyond.ticketing.venue.controller;

import com.beyond.ticketing.venue.dto.*;
import com.beyond.ticketing.venue.service.VenueService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/venues")
public class VenueController {
    private final VenueService venueService;

    @Autowired
    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    /* ******************* COMMON ******************* */
    // 공연장 목록(검색,필터)
    @GetMapping("")
    public ResponseEntity<?> findAll(Pageable pageable, VenueSearchDto searchDto) {
        Page<VenueListDto> venueResDtosList = venueService.findAll(pageable, searchDto);
        return ResponseEntity.status(HttpStatus.OK).body(venueResDtosList);
    }

    // 공연장 상세검색 (검색한 공연장 이미지 클릭하여 상세 정보 조회)
    @GetMapping("/{venueId}")
    public ResponseEntity<?> findById(@PathVariable Long venueId) {
        VenueDetailDto dto = venueService.findById(venueId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 좌석맵 목록
    @GetMapping("/{venueId}/seat-maps")
    public ResponseEntity<?> getVenueSeatMaps(@PathVariable Long venueId, Pageable pageable) {
        Page<VenueSeatMapDto> seatMapListDtosList = venueService.getSeatMapsByVenue(venueId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(seatMapListDtosList);
    }

    // 공연 목록
    @GetMapping("/{venueId}/concerts")
    public ResponseEntity<?> findByIdWithConcert(@PathVariable Long venueId, Pageable pageable) {
        Page<VenueConcertListDto> venueConcertListDtosList = venueService.getConcertsByVenue(venueId, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(venueConcertListDtosList);
    }

    // 근처 공연장
    @GetMapping("/nearby")
    public ResponseEntity<?> findNearby(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "5") Double radiusKm,
            Pageable pageable) {
        Page<VenueNearbyResDto> result = venueService.findNearby(latitude, longitude, radiusKm, pageable);
        return ResponseEntity.ok(result);
    }

    /* ******************* ADMIN ******************* */
    // 좌석맵 목록 (관리자용 — DRAFT 포함 전체 상태)
    @GetMapping("/admin/{venueId}/seat-maps")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getAdminVenueSeatMaps(@PathVariable Long venueId, Pageable pageable) {
        Page<VenueSeatMapDto> result = venueService.getAllSeatMapsByVenueForAdmin(venueId, pageable);
        return ResponseEntity.ok(result);
    }

    // 공연 목록 (관리자용 — 상태 무관 전체 조회)
    @GetMapping("/admin/{venueId}/concerts")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getAdminVenueConcerts(@PathVariable Long venueId, Pageable pageable) {
        Page<VenueConcertListDto> result = venueService.getAllConcertsByVenue(venueId, pageable);
        return ResponseEntity.ok(result);
    }

    // 공연장 등록
    @PostMapping("/admin/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@RequestBody @Valid VenueCreateReqDto reqDto) {
        VenueCreateResDto resDto = venueService.save(reqDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resDto);
    }

    // 공연장 수정 (soft delete 포함 -> VenueStatus : INACTIVE)
    @PutMapping("/admin/update/{venueId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> update(@PathVariable Long venueId, @RequestBody VenueUpdateDto dto) {
        venueService.update(venueId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    /* ******************* ORGANIZER ******************* */
    // Organizer가 쓸 수 있는 venue 목록 (공개 venue만)
    @GetMapping(value = "/organizer", params = "for-concert=true")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Page<OrganizerVenueListDto>> getVenuesForConcert(
            Pageable pageable, OrganizerVenueListDto dto) {

        Page<OrganizerVenueListDto> organizerVenueListDtosList = venueService.getVenuesForConcert(pageable, dto);
        return ResponseEntity.status(HttpStatus.OK).body(organizerVenueListDtosList);
    }

    // TODO Organizer가 선택한 venue의 seatMap (공개) : GET /venues/{venueId}/seat-maps?for-concert=true

    /* ******************* USER (인증 사용자) ******************* */
    // TODO 추천 공연장 : GET /users/me/venues/recommended

}
