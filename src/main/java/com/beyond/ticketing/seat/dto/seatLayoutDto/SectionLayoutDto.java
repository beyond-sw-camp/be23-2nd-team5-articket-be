package com.beyond.ticketing.seat.dto.seatLayoutDto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
    private Long id;           // null이면 신규 구역 생성, 값이 있으면 기존 구역 수정
    private String name;       // 구역 이름 (레이아웃 저장 시 함께 업데이트)
    @JsonProperty("xPos")
    private Double xPos;
    @JsonProperty("yPos")
    private Double yPos;
    @JsonProperty("rotation")
    private Double rotation;
    private String shape;      // 구역 모양 (RECTANGLE)
    private List<SeatLayoutDto> seats;  // null 또는 빈 배열이면 좌석 업데이트 건너뜀

    // 신규 구역 생성 시 필요한 필드 (sectionId == null 일 때 사용)
    private Integer totalRow;
    private Integer seatsPerRow;
    private String initialGrade;
    private String displayColor;
    private String rowLabelType;  // 열 번호 표시 방향 (left, right, none)

    // 좌석 규칙 (rows/cols 범위별 grade, visibility 설정)
    private List<RuleDefinition> rules;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RuleDefinition {
        private String rows;      // "1-3", "1,3,5" 등
        private String cols;      // "1-10", "1,5,10" 등
        private String grade;     // "VIP", "R", "S", "A", "B" 또는 "" (통로)
        private Boolean visible;  // true: 사용, false: 미사용(통로)
    }
}
