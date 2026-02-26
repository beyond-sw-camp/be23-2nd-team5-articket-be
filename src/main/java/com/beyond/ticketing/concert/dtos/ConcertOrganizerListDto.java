package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertOrganizerListDto {
    private Long id;
    private String title;
    private ConcertStatus status;
    private Integer ageLimit;
    private Long seatMapId;
    private String seatMapName;
    private String thumImgUrl;

    public static ConcertOrganizerListDto from(Concert concert) {
        return ConcertOrganizerListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .status(concert.getStatus())
                .ageLimit(concert.getAgeLimit())
                .seatMapId(concert.getSeatMap().getId())
                .seatMapName(concert.getSeatMap().getName())
                .thumImgUrl(concert.getThumImgUrl())
                .build();
    }
}
