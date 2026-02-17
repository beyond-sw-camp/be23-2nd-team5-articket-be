package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertScheduleRequestDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleResponseDto;
import com.beyond.ticketing.concert.service.ConcertScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/organizer/concerts")
public class ConcertScheduleController {

    private final ConcertScheduleService scheduleService;

    @Autowired
    public ConcertScheduleController(ConcertScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping("/{concertId}/schedules")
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


}
