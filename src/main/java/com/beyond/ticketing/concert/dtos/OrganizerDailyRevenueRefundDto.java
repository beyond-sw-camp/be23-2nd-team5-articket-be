package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
// 정산 리포트에서 일별 매출 및 환불 현황을 전달하기 위한 DTO
public class OrganizerDailyRevenueRefundDto {
    private LocalDate date;
    // 해당 날짜의 총 결제 금액 (매출)
    private Long salesAmount;
    // 해당 날짜의 총 환불 금액
    private Long refundAmount;
    // 순매출 (salesAmount - refundAmount)
    private Long netAmount;
}
