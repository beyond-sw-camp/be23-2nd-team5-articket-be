package com.beyond.ticketing.seat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
// 관리자 기준 : 장소 등록 → 좌석 배치도 등록 → seat_definition 일괄 생성
public class SeatDefinitionBulkCreateDto {
    private Long seatMapId;
    private List<SeatDefinitionCreateDto> seats;
}
