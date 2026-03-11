package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertScheduleDetailDto;
import com.beyond.ticketing.concert.service.ConcertScheduleService;
import com.beyond.ticketing.seat.dto.seatDto.SeatResDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/schedule")
public class ConcertScheduleController {
    private final ConcertScheduleService concertScheduleService;

    @Autowired
    public ConcertScheduleController(ConcertScheduleService concertScheduleService) {
        this.concertScheduleService = concertScheduleService;
    }

    /* ******************* COMMON ******************* */
    // 회차 상세 조회
    @GetMapping("/{scheduleId}")
    public ResponseEntity<?> getScheduleDetail(@PathVariable Long scheduleId){
        ConcertScheduleDetailDto concertScheduleDetailDtos = concertScheduleService.getScheduleDetail(scheduleId);
        return ResponseEntity.status(HttpStatus.OK).body(concertScheduleDetailDtos);
    }

    // 회차 좌석맵 조회(배치도+섹션)
    @GetMapping("/{scheduleId}/seat-map")
    public ResponseEntity<?> getSeatMap(@PathVariable Long scheduleId){
        return ResponseEntity.status(HttpStatus.OK).body(concertScheduleService.getSeatMap(scheduleId));
    }

    // 좌석 상태 조회
    @GetMapping("/{scheduleId}/seats")
    public ResponseEntity<List<SeatResDto>> getSeatsForBooking(
            Authentication authentication,
            @PathVariable Long scheduleId
    ) {
        // AnonymousAuthenticationToken(비로그인)이면 null로 처리
        String email = (authentication == null || authentication instanceof AnonymousAuthenticationToken)
                ? null
                : (String) authentication.getPrincipal();

        List<SeatResDto> seats = concertScheduleService.findSeatsBySchedule(scheduleId, email);

        return ResponseEntity.ok(seats);
    }

    // 회차별 등급 가격 조회
    @GetMapping("/{scheduleId}/prices")
    public ResponseEntity<?> getSeatPrices(){
        String dto = null;
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 회차 출연진/캐스팅 조회
    @GetMapping("/{scheduleId}/performers")
    public ResponseEntity<?> getPerformers(){
        String dto = null;
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 회차에 적용되는 정책 조회(공연 정책 + 회차 오버라이드 존재 시)
    @GetMapping("/{scheduleId}/policies")
    public ResponseEntity<?> getPolicies(){
        String dto = null;
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // 회차별 판매 현황 요약(잔여석, 예매율 등)
    @GetMapping("/{scheduleId}/summary")
    public ResponseEntity<?> getSummary(){
        String dto = null;
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

}
