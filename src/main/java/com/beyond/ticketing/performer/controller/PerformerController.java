package com.beyond.ticketing.performer.controller;

import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.performer.dtos.PerformerCreateDto;
import com.beyond.ticketing.performer.service.PerformerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/performer")
public class PerformerController {
    private final PerformerService performerService;
    @Autowired
    public PerformerController(PerformerService performerService) {
        this.performerService = performerService;
    }

    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody @Valid PerformerCreateDto dto){
        Long id = performerService.save(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

}
