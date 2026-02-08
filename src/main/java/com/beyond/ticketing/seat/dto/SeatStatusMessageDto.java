package com.beyond.ticketing.seat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SeatStatusMessageDto {
    private Long seatId;
    private String status; // HOLD, RELEASE, BOOKED
}
