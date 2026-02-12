package com.beyond.ticketing.seat.dto;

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
    private int rowCount;
    private int colCount;
    private int version;
    private SeatMapStatus seatMapStatus;
    private Long venueId;

    public static SeatMapCreateResDto fromEntity(SeatMap seatMap){
        return SeatMapCreateResDto.builder()
                .id(seatMap.getId())
                .name(seatMap.getName())
                .rowCount(seatMap.getRowCount())
                .colCount(seatMap.getColCount())
                .version(seatMap.getVersion())
                .seatMapStatus(seatMap.getSeatMapStatus())
                .venueId(seatMap.getVenue().getId())
                .build();
    }
}
