package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.seat.domain.SeatStatus;
import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConcertScheduleSeatStatusResponseDto {
    private Long seatId;
    private String sectionName;
    private String row;
    private String number;
    private SeatStatus seatStatus;
    private Long price;
    private String displayColor;
}
