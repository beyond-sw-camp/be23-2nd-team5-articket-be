package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerDashboardOverviewDto {
    private Long todaySalesAmount;
    private Long thisMonthSalesAmount;
    private Long totalSalesAmount;
    private Long todayOrderCount;
    private List<OrganizerTopConcertDto> topConcerts;
    private List<OrganizerDailySalesDto> dailySalesLast7Days;
}
