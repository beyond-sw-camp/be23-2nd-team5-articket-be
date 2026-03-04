package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionUpdateDto {
    private String title;
    private MultipartFile mainBannerImage;
    private MultipartFile detailImage;
    private Integer displayOrder;
}
