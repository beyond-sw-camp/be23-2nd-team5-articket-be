package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertScheduleRequestDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleResponseDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleUpdateRequestDto;
import com.beyond.ticketing.concert.service.ConcertScheduleService;
import com.beyond.ticketing.seat.dto.seatDto.SeatResDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/concerts")
public class ConcertScheduleController {

    private final ConcertScheduleService scheduleService;

    @Autowired
    public ConcertScheduleController(ConcertScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    // 스케줄 생성
    @PostMapping("/organizer/{concertId}/schedules")
    public ResponseEntity<ConcertScheduleResponseDto> createSchedule(
            @PathVariable Long concertId,
            @RequestPart("schedule") ConcertScheduleRequestDto requestDto,
            @RequestPart(value = "thumbImg", required = false) MultipartFile thumbImg,
            @RequestPart(value = "detailImgs[]", required = false) MultipartFile[] detailImgsArray) {

        requestDto.setConcertThumbImg(thumbImg);

        List<MultipartFile> detailImgs = detailImgsArray != null ?
                Arrays.asList(detailImgsArray) : new ArrayList<>();
        requestDto.setConcertDetailImgs(detailImgs);

        ConcertScheduleResponseDto response = scheduleService.createSchedule(concertId, requestDto);
        return ResponseEntity.ok(response);
    }
    
    // 스케줄 수정
    @PutMapping("/organizer/schedules/{scheduleId}")
    public ResponseEntity<ConcertScheduleResponseDto> updateSchedule(
            @PathVariable Long scheduleId,
            @RequestPart("schedule") ConcertScheduleUpdateRequestDto requestDto,
            @RequestPart(value = "newThumbImg", required = false) MultipartFile newThumbImg,
            @RequestPart(value = "newDetailImgs[]", required = false) MultipartFile[] newDetailImgsArray) {

        requestDto.setNewThumbImg(newThumbImg);
        List<MultipartFile> newDetailImgs = newDetailImgsArray != null ?
                Arrays.asList(newDetailImgsArray) : new ArrayList<>();
        requestDto.setNewDetailImgs(newDetailImgs);

        return ResponseEntity.ok(scheduleService.updateSchedule(scheduleId, requestDto));
    }
    // 스케줄 조회
    @GetMapping("/organizer/{concertId}/schedules")
    public ResponseEntity<Page<ConcertScheduleResponseDto>> getSchedules(
            @PathVariable Long concertId,
            @PageableDefault(size = 10, sort = "playTime", direction = Sort.Direction.ASC) Pageable pageable) {

        Page<ConcertScheduleResponseDto> schedules = scheduleService.getSchedulesByConcertId(concertId, pageable);
        return ResponseEntity.ok(schedules);
    }

    // 좌석 조회
    @GetMapping("/schedules/{scheduleId}/seats")
    public ResponseEntity<List<SeatResDto>> getSeatsForBooking(@PathVariable Long scheduleId) {

        List<SeatResDto> seats = scheduleService.findSeatsBySchedule(scheduleId);

        return ResponseEntity.ok(seats);
    }

}
