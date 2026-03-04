package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionListDto {
    private Long id;
    private String title;
    private String mainBannerUrl;
    private String detailImageUrl;
    private Integer displayOrder;

    // 검색용 필드
    private String keyword;
}
