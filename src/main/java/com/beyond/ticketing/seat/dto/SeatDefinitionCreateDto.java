package com.beyond.ticketing.seat.dto;

import com.beyond.ticketing.seat.domain.Grade;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SeatDefinitionCreateDto {
    private String section;
    private String seatRow;
    private Long seatNumber;
    private Grade grade;
}
