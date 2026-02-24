package com.beyond.ticketing.performer.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformerScheduleDto {
    private Long id;
    private LocalDateTime playTime;
    private String casting;
    private String concertTitle;
}
