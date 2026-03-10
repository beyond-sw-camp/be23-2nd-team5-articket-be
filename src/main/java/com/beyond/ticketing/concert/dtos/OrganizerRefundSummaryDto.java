package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerRefundSummaryDto {
    // 이번 달 기준 환불/매출 요약
    private Long thisMonthRefundAmount;
    private Long totalRefundAmount;
    private Long thisMonthRefundCount;
    private Long totalRefundCount;
    private Long thisMonthSalesAmount;
    private Long totalSalesAmount;
    private Double thisMonthRefundRate;
}
