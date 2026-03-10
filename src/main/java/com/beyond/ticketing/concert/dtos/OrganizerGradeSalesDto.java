package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 좌석 등급별 판매 현황 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerGradeSalesDto {
    private String grade;
    private Long totalSeats;
    private Long soldSeats;
    private Long remainingSeats;
    private Double soldRate;
}