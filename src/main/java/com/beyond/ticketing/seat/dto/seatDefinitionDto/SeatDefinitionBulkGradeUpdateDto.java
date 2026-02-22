package com.beyond.ticketing.seat.dto.seatDefinitionDto;

import com.beyond.ticketing.seat.domain.Grade;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 좌석(SeatDefinition) 등급 일괄 수정 요청 DTO
 * 여러 좌석을 선택해 한 번에 같은 등급으로 변경할 때 사용
 */
public class SeatDefinitionBulkGradeUpdateDto {
    @NotEmpty(message = "좌석 ID 목록은 비어있을 수 없습니다")
    private List<Long> definitionIds;

    @NotNull(message = "등급은 필수입니다")
    private Grade grade;
}
