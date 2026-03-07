package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerTopConcertDto {
    private Long scheduleId;
    private Long concertId;
    private String title;
    private LocalDateTime playTime;
    private ConcertStatus status;
    private ConcertScheduleStatus scheduleStatus;
    private Long revenue;
    private Long remainingSeats;
    private Long totalSeats;
    private Double bookingRate;
}
