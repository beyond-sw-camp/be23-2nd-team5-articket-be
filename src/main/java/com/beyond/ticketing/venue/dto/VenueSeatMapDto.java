package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VenueSeatMapDto {
    private Long id;
    private String name; // 배치도 이름 (콘서트형, VIP확장형)
    private Long version;
    private Integer totalSeats; // 전체 섹션 좌석수 합계
    private String venueName;
    private SeatMapStatus seatMapStatus;
    private String thumbnailUrl; // 배치도 썸네일 이미지


    private Integer rowCount;   // 관리자 - 배치도 관리 - 각 배치도의 행/열, 섹션수 계산용
    private Integer colCount;
    private Integer sectionCount;

    public static VenueSeatMapDto fromEntity(SeatMap seatMap) {
        int totalSeats = seatMap.getSectionList().stream()
                .mapToInt(SeatSection::getTotalSeats)
                .sum();

        return VenueSeatMapDto.builder()
                .id(seatMap.getId())
                .name(seatMap.getName())
                .version(seatMap.getVersion())
                .totalSeats(totalSeats)
                .venueName(seatMap.getVenue().getName())
                .seatMapStatus(seatMap.getSeatMapStatus())
                .thumbnailUrl(seatMap.getThumbnailUrl())
                .rowCount(seatMap.getTotalRow())
                .colCount(seatMap.getTotalCol())
                .sectionCount(seatMap.getSectionCount())
                .build();
    }
}