package com.beyond.ticketing.seat.dto.seatMapDto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.venue.domain.Venue;
import jakarta.validation.constraints.NotNull;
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

    public SeatMap toEntity(Venue venue, Long version){
        return SeatMap.builder()
                .name(this.name)
                .version(version)
                .seatMapStatus(SeatMapStatus.DRAFT)
                .venue(venue)
                .build();
    }
}
