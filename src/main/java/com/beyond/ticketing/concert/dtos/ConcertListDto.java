package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertListDto {
    private Long id;
    private String title;
    private String category;
    private String status;
    private ConcertMemberResDto concertMemberResDto;
    private ConcertSeatMapResDto concertSeatMapResDto;
    private int ageLimit;

    public static ConcertListDto fromEntity(Concert concert) {
        if (concert == null) return null;

        return ConcertListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                .status(concert.getStatus() != null ? concert.getStatus().toString() : null)
                .ageLimit(concert.getAgeLimit())
                .concertMemberResDto(
                        concert.getMember() == null ? null :
                                ConcertMemberResDto.builder()
                                        .id(concert.getMember().getId())
                                        .name(concert.getMember().getName())
                                        .build()
                )
                .concertSeatMapResDto(
                        concert.getSeatMap() == null ? null :
                                ConcertSeatMapResDto.builder()
                                        .id(concert.getSeatMap().getId())
                                        .version(concert.getSeatMap().getVersion())
                                        .build()
                )
                .build();
    }
}
