package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SeatSectionDto {
    private Long sectionId;
    private String sectionName;
    private Integer totalSeats;
    private Integer rowCount;
    private Integer seatsPerRow;
    private Long minPrice;
    private Long maxPrice;
}
