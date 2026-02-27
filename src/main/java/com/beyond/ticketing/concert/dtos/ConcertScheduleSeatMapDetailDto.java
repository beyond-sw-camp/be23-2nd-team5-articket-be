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

    // 스테이지(무대) 정보 - 하위 호환용 단일 stage
    private Double stageX;
    private Double stageY;
    private Double stageWidth;
    private Double stageHeight;
    private Double stageRotation;

    // 여러 무대(stage) JSON 배열
    private String stageListJson;
}
