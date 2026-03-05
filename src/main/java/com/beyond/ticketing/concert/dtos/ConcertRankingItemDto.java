package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertRankingItemDto {
    private int rank;
    private Long concertId;
    private String title;
    private String category;
    private String venueName;
    private LocalDateTime scheduleStartDate;
    private LocalDateTime scheduleEndDate;
    private String posterUrl;
    private Long bookingCount;
    private Double bookingRate;
    private Integer rankDiff;
}
