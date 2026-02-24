package com.beyond.ticketing.seat.dto.seatLayoutDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
// 개별 구역 (A구역의 이름, 위치, 회전각도, 그리고 그 안의 좌석들)
public class SectionLayoutDto {
    private Long sectionId;
    private String name;       // 구역 이름 (레이아웃 저장 시 함께 업데이트)
    private Double xPos;
    private Double yPos;
    private Double rotation;
    private List<SeatLayoutDto> seats;  // null 또는 빈 배열이면 좌석 업데이트 건너뜀
}
