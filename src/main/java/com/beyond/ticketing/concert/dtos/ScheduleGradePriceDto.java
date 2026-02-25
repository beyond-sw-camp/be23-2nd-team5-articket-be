package com.beyond.ticketing.concert.dtos;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ScheduleGradePriceDto {
    private String gradeName;
    private Long price;
}
