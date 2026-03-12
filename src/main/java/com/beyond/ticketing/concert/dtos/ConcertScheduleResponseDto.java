package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertScheduleResponseDto {
    private Long id;
    private LocalDateTime playTime;
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;
    private ConcertScheduleStatus status;
    private String concertThumbImgUrl;
    private List<String> concertDetailImgUrls;
    private Map<String, Long> availabilityByGrade;
    private Long totalSeats;
    private Long soldSeats;
    private Integer occupancyRate;
}