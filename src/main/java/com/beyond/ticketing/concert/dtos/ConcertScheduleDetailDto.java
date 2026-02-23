package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertScheduleDetailDto {
    private Long id;
    private LocalDateTime playTime;
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;
    private ConcertScheduleStatus status;
    private String concertThumbImgUrl;
    private List<String> concertDetailImgUrls;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // 연관 공연 기본 정보
    private Long concertId;
    private String concertTitle;
    private String venueName;
    
    // 판매 현황 요약
    private Integer totalSeats;
    private Integer reservedSeats;
    private Integer availableSeats;
    private Double bookingRate;  // 0.0 ~ 100.0
    
    // 가격 정보 (최저가/최고가)
    private Long minPrice;
    private Long maxPrice;
}