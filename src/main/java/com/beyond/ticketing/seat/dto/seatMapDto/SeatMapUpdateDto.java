package com.beyond.ticketing.seat.dto.seatMapDto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SeatMapUpdateDto {
    private String name;

    // 추가 변경사항 있을 가능성 있음
}
