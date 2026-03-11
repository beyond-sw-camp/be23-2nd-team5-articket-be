package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// 좌석맵 전체와 요약 카드 수치를 한 번에 내려주는 DTO
public class OrganizerSeatMapInsightDto {
    // 선택된 공연/회차 정보
    private Long concertId;
    private Long scheduleId;
    private String concertTitle;
    private String scheduleLabel;

    // 요약 카드용 수치
    private Long totalSeatCount;
    private Long soldSeatCount;
    private Long canceledSeatCount;
    private Long availableSeatCount;
    private Double occupancyRate;

    // 강조 대상 주문 정보
    private Long highlightOrderId;
    private List<Long> highlightSeatIds;

    // 단일 stage 필드 (하위 호환)
    private Double stageX;
    private Double stageY;
    private Double stageWidth;
    private Double stageHeight;
    private Double stageRotation;

    // 다중 stage 지원용 JSON
    private String stageListJson;

    // 좌석맵 렌더링용 좌석 목록
    private List<OrganizerSeatMapSeatDto> seats;
}
