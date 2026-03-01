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
                .build();
    }
}