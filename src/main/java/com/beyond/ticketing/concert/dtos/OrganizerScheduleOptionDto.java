package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 주최자 좌석 인사이트 화면에서 회차 선택 옵션으로 사용하는 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerScheduleOptionDto {
    private Long concertId;
    private String concertTitle;
    private Long scheduleId;
    private String scheduleLabel;
}