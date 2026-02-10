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
@RequestMapping("/venue")
public class VenueController {
    private final VenueService venueService;

    @Autowired
    public VenueController(VenueService venueService) {
        this.venueService = venueService;
    }

    //관리자 공연장 등록
    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VenueCreateResDto> createVenue(@RequestBody @Valid VenueCreateReqDto reqDto){
        VenueCreateResDto resDto = venueService.createVenue(reqDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resDto);
    }
    // 공연장 검색
    @GetMapping("/list")
    public ResponseEntity<?> findAll(Pageable pageable, VenueSearchDto searchDto){
        Page<VenueListDto> venueResDtosList = venueService.findAll(pageable, searchDto);
        return ResponseEntity.status(HttpStatus.OK).body(venueResDtosList);
    }
    // 공연장 상세검색 (검색한 공연장 이미지 클릭하여 상세 정보 조회)
    @GetMapping("/{venueId}")
    public ResponseEntity<?> findById(@PathVariable Long venueId){
        VenueDetailDto dto = venueService.findById(venueId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }
    // 공연장 수정 (soft delete 포함 -> VenueStatus : INACTIVE)
    @PutMapping("/update/{venueId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> update(@PathVariable Long venueId, @RequestBody VenueUpdateDto dto){
        venueService.updateVenue(venueId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

}
