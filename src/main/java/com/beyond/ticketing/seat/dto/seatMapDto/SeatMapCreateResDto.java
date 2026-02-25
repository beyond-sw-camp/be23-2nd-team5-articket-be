package com.beyond.ticketing.seat.dto.seatMapDto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//좌석 배치도 생성 후 결과 응답 DTO
public class SeatMapCreateResDto {
    private Long id;
    private String name;
    private Long version;
    private SeatMapStatus seatMapStatus;
    private Long venueId;
    private String thumbnailUrl;

    public static SeatMapCreateResDto fromEntity(SeatMap seatMap){
        return SeatMapCreateResDto.builder()
                .id(seatMap.getId())
                .name(seatMap.getName())
                .version(seatMap.getVersion())
                .seatMapStatus(seatMap.getSeatMapStatus())
                .venueId(seatMap.getVenue().getId())
                .thumbnailUrl(seatMap.getThumbnailUrl())
                .build();
    }
}
