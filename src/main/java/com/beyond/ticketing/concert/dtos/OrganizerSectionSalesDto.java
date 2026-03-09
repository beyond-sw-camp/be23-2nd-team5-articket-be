package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 구역(섹션)별 판매 현황 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerSectionSalesDto {
    private String sectionName;
    private Long totalSeats;
    private Long soldSeats;
    private Long remainingSeats;
    private Double soldRate;
}
