package com.beyond.ticketing.seat.dto.seatDefinitionDto;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 좌석 정의(SeatDefinition) 조회 응답 DTO
 * 관리자 좌석 그리드·등급 수정 시 사용
 */
public class SeatDefinitionResDto {
    private Long id;
    private Long seatSectionId;
    private Integer rowNo;
    private Integer seatNo;
    private String gradeDefault;
    private Boolean isVisible;

    public static SeatDefinitionResDto fromEntity(SeatDefinition def) {
        return SeatDefinitionResDto.builder()
                .id(def.getId())
                .seatSectionId(def.getSeatSection().getId())
                .rowNo(def.getRowNo())
                .seatNo(def.getSeatNo())
                .gradeDefault(def.getGradeDefault())
                .isVisible(def.getIsVisible())
                .build();
    }
}
