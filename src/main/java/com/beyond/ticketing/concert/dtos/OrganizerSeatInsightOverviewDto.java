package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 주최자 좌석 인사이트 화면 전체 응답 DTO
 * - 구역별 판매 동향
 * - 등급별 판매율
 * - 전체 잔여석 현황
 * 을 한 번에 내려준다.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerSeatInsightOverviewDto {
    private List<OrganizerSectionSalesDto> sectionSales;
    private List<OrganizerGradeSalesDto> gradeSales;
    private Long totalSeats;
    private Long soldSeats;
    private Long remainingSeats;
    private Double soldRate;
}
