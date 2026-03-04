package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.PromotionDetailDto;
import com.beyond.ticketing.concert.dtos.PromotionListDto;
import com.beyond.ticketing.concert.service.PromotionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/promotions")
@RequiredArgsConstructor
public class PromotionController {
    private final PromotionService promotionService;

    @GetMapping("")
    public ResponseEntity<List<PromotionListDto>> findAll() {
        return ResponseEntity.ok(promotionService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PromotionDetailDto> findById(@PathVariable Long id) {
        return ResponseEntity.ok(promotionService.findById(id));
    }
}
