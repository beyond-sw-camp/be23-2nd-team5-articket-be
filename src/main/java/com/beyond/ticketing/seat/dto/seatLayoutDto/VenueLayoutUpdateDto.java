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
// 전체 도화지 (여러 구역을 담음)
public class VenueLayoutUpdateDto {
    // 여러 구역의 정보를 담는 리스트
    private List<SectionLayoutDto> sections;
}