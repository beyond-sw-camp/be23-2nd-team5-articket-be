package com.beyond.ticketing.seat.controller;

import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.seat.service.SeatHoldService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/seat")
public class SeatController {
    private final SeatHoldService seatHoldService;

    @Autowired
    public SeatController(SeatHoldService seatHoldService) {
        this.seatHoldService = seatHoldService;
    }

    @PostMapping("/{seatId}/hold")
    public ResponseEntity<?> holdSeat(@PathVariable Long seatId){
        seatHoldService.holdSeat(seatId);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }
}