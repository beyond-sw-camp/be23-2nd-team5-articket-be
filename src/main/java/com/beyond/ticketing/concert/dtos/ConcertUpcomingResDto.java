package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ConcertUpcomingResDto {
    private Long id;
    private String title;
    private ConcertCategory category;
    private String venueName;
    private LocalDateTime ticketingOpenAt;
    private LocalDateTime scheduleStartDate;
    private String thumImgUrl;
    private ConcertStatus status;

    public static ConcertUpcomingResDto fromEntity(Concert concert) {
        return ConcertUpcomingResDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .category(concert.getCategory())
                .venueName(concert.getSeatMap().getVenue().getName())
                .ticketingOpenAt(concert.getTicketingOpenAt())
                .scheduleStartDate(concert.getScheduleStartDate())
                .thumImgUrl(concert.getThumImgUrl())
                .status(concert.getStatus())
                .build();
    }
}
