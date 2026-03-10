package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 주최자 정산/리포트 화면 응답 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerSettlementReportDto {
    // 환불 요약 카드 영역
    private OrganizerRefundSummaryDto refundSummary;
    // 일별 매출/환불 이중 차트 영역
    private List<OrganizerDailyRevenueRefundDto> dailyRevenueRefunds;
    // 기존 월별 정산 테이블 영역
    private List<OrganizerSettlementRowDto> monthlySettlements;
}
