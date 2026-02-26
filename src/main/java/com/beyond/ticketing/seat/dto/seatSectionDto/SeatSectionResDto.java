package com.beyond.ticketing.seat.dto.seatSectionDto;

import com.beyond.ticketing.seat.domain.SeatSection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 섹션 조회 응답 DTO
 * (등급은 구역이 아닌 좌석 단위이므로 포함하지 않음)
 */
public class SeatSectionResDto {
    private Long id;
    private String name;
    private String displayColor;
    private Integer rows;
    private Integer seatsPerRow;
    private Long seatMapId;
    private Integer totalSeats;  // rows × seatsPerRow 계산값
    private Double xPos;
    private Double yPos;
    private Double rotation;
    private String shape;
    private String rowLabelType;

    public static SeatSectionResDto fromEntity(SeatSection section) {
        return SeatSectionResDto.builder()
                .id(section.getId())
                .name(section.getName())
                .displayColor(section.getDisplayColor())
                .rows(section.getTotalRow())
                .seatsPerRow(section.getSeatsPerRow())
                .seatMapId(section.getSeatMap().getId())
                .totalSeats(section.getTotalSeats())
                .xPos(section.getXPos())
                .yPos(section.getYPos())
                .rotation(section.getRotation())
                .shape(section.getShape())
                .rowLabelType(section.getRowLabelType())
                .build();
    }
}
