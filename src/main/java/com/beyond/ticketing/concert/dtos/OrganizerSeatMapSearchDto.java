package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// 좌석 인사이트 화면에서 공연/회차/특정 주문 기준으로 조회하기 위한 DTO
public class OrganizerSeatMapSearchDto {

    // 공연 선택값
    private Long concertId;
    // 회차 선택값
    private Long scheduleId;
    // 특정 주문 좌석 강조용 주문 ID
    private Long orderId;
}