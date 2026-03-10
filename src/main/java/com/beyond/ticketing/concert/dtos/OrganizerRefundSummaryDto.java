package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Data;
import lombok.NoArgsConstructor;

@Getter
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// 이번 달 기준 환불/매출 요약
public class OrganizerRefundSummaryDto {
    // 이번 달 환불 총액
    private Long thisMonthRefundAmount;
    // 전체 누적 환불 총액
    private Long totalRefundAmount;
    // 이번 달 환불 건수
    private Long thisMonthRefundCount;
    // 전체 누적 환불 건수
    private Long totalRefundCount;
    // 이번 달 총 매출액 (환불률 계산용)
    private Long thisMonthSalesAmount;
    // 전체 누적 매출액
    private Long totalSalesAmount;
    // 이번 달 환불률 (%)
    private Double thisMonthRefundRate;
}
