package com.beyond.ticketing.seat.dto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.venue.domain.Venue;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//좌석 배치도 생성 DTO
public class SeatMapCreateReqDto {
    private Long venueId;      // 어떤 공연장인지
    private String name;       // 배치도 이름
    private Integer rowCount;  // 행 개수
    private Integer colCount;  // 열 개수

    public SeatMap toEntity(Venue venue, int version){
        return SeatMap.builder()
                .name(this.name)
                .version(version)
                .seatMapStatus(SeatMapStatus.DRAFT)
                .rowCount(this.getRowCount())
                .colCount(this.getColCount())
                .venue(venue)
                .build();
    }
}
