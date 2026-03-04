package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.PromotionCreateDto;
import com.beyond.ticketing.concert.dtos.PromotionDetailDto;
import com.beyond.ticketing.concert.dtos.PromotionListDto;
import com.beyond.ticketing.concert.dtos.PromotionUpdateDto;
import com.beyond.ticketing.concert.service.PromotionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/promotions")
public class PromotionController {
    private final PromotionService promotionService;

    @Autowired
    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @GetMapping("")
    public ResponseEntity<Page<PromotionListDto>> findAll(
            @PageableDefault(size = 10, sort = "displayOrder", direction = Sort.Direction.ASC) Pageable pageable,
            @ModelAttribute PromotionListDto dto
    ) {
        return ResponseEntity.ok(promotionService.findAll(pageable, dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PromotionDetailDto> findById(@PathVariable Long id) {
        return ResponseEntity.ok(promotionService.findById(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("")
    public ResponseEntity<Long> create(
            @RequestPart("promotion") PromotionCreateDto dto,
            @RequestPart(value = "mainBannerImage", required = false) MultipartFile mainBannerImage,
            @RequestPart(value = "detailImage", required = false) MultipartFile detailImage
    ) {
        Long id = promotionService.create(dto, mainBannerImage, detailImage).getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/update") // PATCH 대신 POST 사용 권장 (Multipart 호환성)
    public ResponseEntity<Void> update(
            @PathVariable Long id,
            @RequestPart("promotion") PromotionUpdateDto dto,
            @RequestPart(value = "mainBannerImage", required = false) MultipartFile mainBannerImage,
            @RequestPart(value = "detailImage", required = false) MultipartFile detailImage
    ) {
        promotionService.update(id, dto, mainBannerImage, detailImage);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        promotionService.delete(id);
        return ResponseEntity.ok().build();
    }
}
