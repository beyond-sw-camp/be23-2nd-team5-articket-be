package com.beyond.ticketing.performer.controller;
import com.beyond.ticketing.member.service.MemberService;
import com.beyond.ticketing.performer.dtos.PerformerCreateDto;
import com.beyond.ticketing.performer.dtos.PerformerMemberListDto;
import com.beyond.ticketing.performer.service.PerformerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/performer")
public class PerformerController {
    private final MemberService memberService;
    private final PerformerService performerService;
    @Autowired
    public PerformerController(MemberService memberService, PerformerService performerService) {
        this.memberService = memberService;
        this.performerService = performerService;
    }
    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody @Valid PerformerCreateDto dto){
        Long id = performerService.save(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }
    @PostMapping("/like")
    public void like(@RequestParam Long id){
        performerService.like(id);
    }
    @DeleteMapping("/deleteLike")
    public void deleteLike(@RequestParam Long id){
        performerService.deleteLike(id);
    }
    //공연자멤버 좋아요 전체조회
    @GetMapping("/likeList")
    public List<PerformerMemberListDto> likeList(){
        return performerService.likeList();
    }
}
