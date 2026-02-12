package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertListDto;
import com.beyond.ticketing.concert.service.ConcertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/concerts")
public class ConcertController {
    private final ConcertService concertService;

    @Autowired
    public ConcertController(ConcertService concertService) {
        this.concertService = concertService;
    }

    // 공연목록
    @GetMapping("")
    public ResponseEntity<?> findAll(Pageable pageable, ConcertListDto dto){
        Page<ConcertListDto> concertResDtoList = concertService.findAll(pageable, dto);
        return ResponseEntity.status(HttpStatus.OK).body(concertResDtoList);
    }
}
