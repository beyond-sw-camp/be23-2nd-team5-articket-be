package com.beyond.ticketing.seat.controller;

import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.dto.SeatMapCreateReqDto;
import com.beyond.ticketing.seat.dto.SeatMapCreateResDto;
import com.beyond.ticketing.seat.dto.SeatMapUpdateDto;
import com.beyond.ticketing.seat.service.SeatMapService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/seatMap")
public class SeatMapController {

    private final SeatMapService seatMapService;

    @Autowired
    public SeatMapController(SeatMapService seatMapService) {
        this.seatMapService = seatMapService;
    }
    // 좌석 배치도 생성
    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@RequestBody SeatMapCreateReqDto reqDto){
        SeatMapCreateResDto resDto = seatMapService.save(reqDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resDto);
    }
    // 좌석 배치도 수정(only 배치도명)
    // 좌석 행,열을 수정하려면 새 버전 배치도 작성 (기존에 생성된 좌석 개수와 안 맞게 됨)
    @PatchMapping("/updateName/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateName(@PathVariable Long id, @RequestBody SeatMapUpdateDto dto){
        seatMapService.updateName(id, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }
    // 좌석 배치도 상태 변경(DRAFT, PUBLISHED, ARCHIVED)
    @PatchMapping("/updateStatus/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestParam SeatMapStatus status){
        seatMapService.updateStatus(id, status);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }
}
