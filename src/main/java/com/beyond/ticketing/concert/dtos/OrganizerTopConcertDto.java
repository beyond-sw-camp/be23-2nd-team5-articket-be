package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerTopConcertDto {
    private Long concertId;
    private String title;
    private ConcertStatus status;
    private Long revenue;
    private Long remainingSeats;
    private Long totalSeats;
    private Double bookingRate;
}
