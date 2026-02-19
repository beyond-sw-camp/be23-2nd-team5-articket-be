package com.beyond.ticketing.seat.dto.seatDefinitionDto;

import com.beyond.ticketing.seat.domain.Grade;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 좌석(SeatDefinition) 등급 단일 수정 요청 DTO
 */
public class SeatDefinitionGradeUpdateDto {
    @NotNull(message = "등급은 필수입니다")
    private Grade grade;
}
