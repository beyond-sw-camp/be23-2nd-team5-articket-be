package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 월별 정산 행 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerSettlementRowDto {
    private String settlementMonth;
    private Long totalRevenue;
    private Long settlementAmount;
    private String payoutStatus;
}