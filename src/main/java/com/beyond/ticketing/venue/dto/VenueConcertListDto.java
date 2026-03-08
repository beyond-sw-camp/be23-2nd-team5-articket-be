package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VenueConcertListDto {
    private Long id;
    private String title;
    private ConcertStatus status;
    private String organizerEmail;

    public static VenueConcertListDto fromEntity(Concert concert) {
        return VenueConcertListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .status(concert.getStatus())
                .organizerEmail(concert.getMember().getEmail())
                .build();
    }
}
