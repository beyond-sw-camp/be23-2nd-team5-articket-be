package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertPolicyCreateDto;
import com.beyond.ticketing.concert.dtos.ConcertPolicyResDto;
import com.beyond.ticketing.concert.service.ConcertPolicyService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/concerts")
public class ConcertPolicyController {
    
    private final ConcertPolicyService policyService;

    @Autowired
    public ConcertPolicyController(ConcertPolicyService policyService) {
        this.policyService = policyService;
    }

    // 공연 정책 생성
    @PostMapping("/{concertId}/policies")
    public ResponseEntity<ConcertPolicyResDto> createPolicy(
            @PathVariable Long concertId,
            @Valid @RequestBody ConcertPolicyCreateDto dto) {
        ConcertPolicyResDto result = policyService.createPolicy(concertId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    // 공연 정책 검색
    @GetMapping("/{concertId}/policies")
    public ResponseEntity<List<ConcertPolicyResDto>> getPolicies(@PathVariable Long concertId) {
        // do something
        return null;
    }
}
