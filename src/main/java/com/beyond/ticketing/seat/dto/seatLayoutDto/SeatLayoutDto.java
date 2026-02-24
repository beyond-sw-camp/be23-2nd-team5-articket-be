package com.beyond.ticketing.seat.dto.seatLayoutDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 프론트엔드에서 변경된 좌석 정보(통로 여부, 등급)를 배열로 모아서 한 번에 서버로 보내는 DTO
 * 레이아웃 업데이트용 DTO
 * 개별 좌석
 */
public class SeatLayoutDto {
    private Long definitionId;
    private String grade;
    private Boolean isVisible;
}
