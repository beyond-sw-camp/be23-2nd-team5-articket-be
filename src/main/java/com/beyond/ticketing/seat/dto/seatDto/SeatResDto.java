package com.beyond.ticketing.seat.dto.seatDto;

import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SeatResDto {

    private Long seatId;
    private Long sectionId;
    private String sectionName;
    private String sectionColor;

    // 프론트엔드 렌더링을 위한 구역의 위치 정보
    private Double sectionX;
    private Double sectionY;
    private Double sectionRotation;
    private String sectionShape;
    private String rowLabelType;    // 열 번호 표시 방향 (left, right, none)

    // 스테이지 정보 (모든 좌석에 중복 포함되지만, 별도 API 호출 없이 렌더링하기 위함)
    private Double stageX;
    private Double stageY;
    private Double stageWidth;
    private Double stageHeight;
    private Double stageRotation;

    private Integer rowNo;         // 예: 1 (열)
    private Integer seatNo;        // 예: 15 (번)
    private String grade;
    private Long price;
    private SeatStatus status;
    private Boolean isVisible;     // false: 통로/빈자리 (프론트에서 렌더링 제외)

    public static SeatResDto fromEntity(Seat seat) {
        SeatDefinition def = seat.getSeatDefinition();
        SeatSection section = def.getSeatSection();
        SeatMap map = section.getSeatMap();

        return SeatResDto.builder()
                .seatId(seat.getId())
                .sectionId(section.getId())
                .sectionName(section.getName())
                .sectionColor(section.getDisplayColor())
                .sectionX(section.getXPos())
                .sectionY(section.getYPos())
                .sectionRotation(section.getRotation())
                .sectionShape(section.getShape())
                .rowLabelType(section.getRowLabelType())
                .stageX(map.getStageX())
                .stageY(map.getStageY())
                .stageWidth(map.getStageWidth())
                .stageHeight(map.getStageHeight())
                .stageRotation(map.getStageRotation())
                .rowNo(def.getRowNo())
                .seatNo(def.getSeatNo())
                .grade(def.getGradeDefault()) // 관리자가 정해둔 그 등급 명칭!
                .price(seat.getPrice()) // 주최자가 매핑해둔 실제 가격!
                .status(seat.getSeatStatus())
                .isVisible(def.getIsVisible())
                .build();
    }
}
