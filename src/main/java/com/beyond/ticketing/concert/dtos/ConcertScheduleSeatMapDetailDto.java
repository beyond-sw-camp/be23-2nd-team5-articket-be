package com.beyond.ticketing.concert.dtos;

import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConcertScheduleSeatMapDetailDto {
    private Long seatMapId;
    private String seatMapName;
    private String venueName;

    // 섹션 목록 (좌석 배치용)
    private List<SeatSectionDto> sections;

    // 전체 통계
    private Integer totalSeats;
    private Double avgPrice;
}
