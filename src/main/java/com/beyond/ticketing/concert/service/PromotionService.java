package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Promotion;
import com.beyond.ticketing.concert.dtos.PromotionDetailDto;
import com.beyond.ticketing.concert.dtos.PromotionListDto;
import com.beyond.ticketing.concert.repository.PromotionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PromotionService {
    private final PromotionRepository promotionRepository;

    @Transactional(readOnly = true)
    public List<PromotionListDto> findAll() {
        return promotionRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(p -> PromotionListDto.builder()
                        .id(p.getId())
                        .mainBannerUrl(p.getMainBannerUrl())
                        .displayOrder(p.getDisplayOrder())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PromotionDetailDto findById(Long id) {
        Promotion p = promotionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("프로모션을 찾을 수 없습니다."));
        return PromotionDetailDto.builder()
                .id(p.getId())
                .title(p.getTitle())
                .mainBannerUrl(p.getMainBannerUrl())
                .detailImageUrl(p.getDetailImageUrl())
                .build();
    }
}
