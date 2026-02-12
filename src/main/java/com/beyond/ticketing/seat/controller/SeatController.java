package com.beyond.ticketing.seat.controller;

import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.seat.service.SeatHoldService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/seat")
public class SeatController {
    private final SeatHoldService seatHoldService;

    @Autowired
    public SeatController(SeatHoldService seatHoldService) {
        this.seatHoldService = seatHoldService;
    }
    // 좌석 선점
    @PostMapping("/{seatId}/hold")
    public ResponseEntity<?> holdSeat(@PathVariable Long seatId){
        seatHoldService.holdSeat(seatId);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    // 좌석 선점 해제 (선점창을 닫았을때 쓸 메서드, 테스트 위한 url 설정한 것)
    @DeleteMapping("/{seatId}/hold")
    public ResponseEntity<?> releaseSeat(@PathVariable Long seatId){
        seatHoldService.releaseSeat(seatId);
        return ResponseEntity.ok().build();
    }
}