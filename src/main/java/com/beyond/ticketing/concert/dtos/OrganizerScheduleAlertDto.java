package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 주최자 대시보드에서 운영 체크가 필요한 회차를 표시하기 위한 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerScheduleAlertDto {
    private Long concertId;
    private Long scheduleId;
    private String concertTitle;
    private LocalDateTime playTime;
    private ConcertScheduleStatus scheduleStatus;
    private Long totalSeats;
    private Long remainingSeats;
    private Double bookingRate;
}