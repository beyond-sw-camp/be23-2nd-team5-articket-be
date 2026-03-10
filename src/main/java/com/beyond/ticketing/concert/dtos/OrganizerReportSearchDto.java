package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerReportSearchDto {
    private Long concertId;
    private Long scheduleId;
    // Enum 대신 String으로 파라미터를 받아 유연성을 확보
    private String status;
    private String keyword;
}