package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Promotion;
import com.beyond.ticketing.concert.dtos.PromotionCreateDto;
import com.beyond.ticketing.concert.dtos.PromotionDetailDto;
import com.beyond.ticketing.concert.dtos.PromotionListDto;
import com.beyond.ticketing.concert.dtos.PromotionUpdateDto;
import com.beyond.ticketing.concert.repository.PromotionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PromotionService {
    private final PromotionRepository promotionRepository;
    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucket;

    @Transactional(readOnly = true)
    public List<PromotionListDto> findAll() {
        return promotionRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(p -> PromotionListDto.builder()
                        .id(p.getId())
                        .mainBannerUrl(p.getMainBannerUrl())
                        .detailImageUrl(p.getDetailImageUrl())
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

    public Promotion create(PromotionCreateDto dto, MultipartFile mainBannerImage, MultipartFile detailImage) {
        String mainBannerUrl = null;
        String detailImageUrl = null;

        if (mainBannerImage != null && !mainBannerImage.isEmpty()) {
            mainBannerUrl = uploadS3Image(mainBannerImage, "promotion/banner");
        }
        if (detailImage != null && !detailImage.isEmpty()) {
            detailImageUrl = uploadS3Image(detailImage, "promotion/detail");
        }

        Promotion promotion = Promotion.builder()
                .title(dto.getTitle())
                .mainBannerUrl(mainBannerUrl)
                .detailImageUrl(detailImageUrl)
                .displayOrder(dto.getDisplayOrder())
                .build();
        return promotionRepository.save(promotion);
    }

    public void update(Long id, PromotionUpdateDto dto, MultipartFile mainBannerImage, MultipartFile detailImage) {
        Promotion promotion = promotionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("프로모션을 찾을 수 없습니다."));

        String mainBannerUrl = promotion.getMainBannerUrl();
        String detailImageUrl = promotion.getDetailImageUrl();

        if (mainBannerImage != null && !mainBannerImage.isEmpty()) {
            mainBannerUrl = uploadS3Image(mainBannerImage, "promotion/banner");
        }
        if (detailImage != null && !detailImage.isEmpty()) {
            detailImageUrl = uploadS3Image(detailImage, "promotion/detail");
        }

        promotion.updatePromotion(dto.getTitle(), mainBannerUrl, detailImageUrl, dto.getDisplayOrder());
    }

    public void delete(Long id) {
        Promotion promotion = promotionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("프로모션을 찾을 수 없습니다."));
        promotionRepository.delete(promotion);
    }

    private String uploadS3Image(MultipartFile img, String folder) {
        String fileName = folder + "/" + UUID.randomUUID() + "_" + img.getOriginalFilename();
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(fileName)
                    .contentType(img.getContentType())
                    .build();
            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(img.getBytes()));
            return s3Client.utilities().getUrl(b -> b.bucket(bucket).key(fileName)).toExternalForm();
        } catch (IOException e) {
            log.error("S3 업로드 에러: {}", e.getMessage());
            throw new RuntimeException("이미지 업로드에 실패했습니다.");
        }
    }
}
