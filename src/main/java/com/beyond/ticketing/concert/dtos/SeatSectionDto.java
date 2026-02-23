package com.beyond.ticketing.concert.dtos;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SeatSectionDto {
    private Long sectionId;
    private String sectionName;
    private String displayColor;
    private Integer totalSeats;
    private Integer rowCount;
    private Integer seatsPerRow;
    private Long minPrice;
    private Long maxPrice;
}
