package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BestReviewResDto {
    private Long id;
    private Long concertId;
    private String concertTitle;
    private String concertThumbnailUrl;
    private String nickname;
    private Integer rating;
    private String content;
}
