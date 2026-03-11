package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.UserConcert;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LikedConcertResDto {
    private Long concertId;
    private String title;
    private String posterUrl;
    private String category;
    private String venueName;

    public static LikedConcertResDto fromEntity(UserConcert uc) {
        return LikedConcertResDto.builder()
                .concertId(uc.getConcert().getId())
                .title(uc.getConcert().getTitle())
                .posterUrl(uc.getConcert().getThumImgUrl())
                .category(uc.getConcert().getCategory() != null ? uc.getConcert().getCategory().name() : null)
                .venueName(uc.getConcert().getSeatMap().getVenue().getName())
                .build();
    }
}
