package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertStatsDto {
    private Long concertId;
    private String title;
    private Long totalSeats;
    private Long availableSeats;
    private Long reservedSeats;
    private Long soldSeats;
    private Double occupancyRate;

    private boolean seatsGenerated;
}
