package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.seat.domain.SeatMap;
import lombok.*;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertOrganizerDetailDto {
    private Long id;
    private String title;
    private ConcertStatus status;
    private Integer ageLimit;
    private Long seatMapId;
    private String seatMapName;
    private String organizerEmail;
    private String thumImgUrl;
    private java.util.List<String> detailImgUrls;
    private String category;
    private java.time.LocalDateTime scheduleStartDate;
    private java.time.LocalDateTime scheduleEndDate;
    private java.time.LocalDateTime ticketingOpenAt;
    private Long bookingCount;
    private Long likeCount;
    private Long reviewCount;

    public static ConcertOrganizerDetailDto from(Concert concert, SeatMap seatMap) {
        return ConcertOrganizerDetailDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .status(concert.getStatus())
                .ageLimit(concert.getAgeLimit())
                .seatMapId(seatMap.getId())
                .seatMapName(seatMap.getName())
                .organizerEmail(concert.getMember().getEmail())
                .thumImgUrl(concert.getThumImgUrl())
                .detailImgUrls(new java.util.ArrayList<>(concert.getDetailImgUrls()))
                .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                .scheduleStartDate(concert.getScheduleStartDate())
                .scheduleEndDate(concert.getScheduleEndDate())
                .ticketingOpenAt(concert.getTicketingOpenAt())
                .bookingCount(concert.getBookingCount())
                .likeCount(concert.getLikeCount())
                .reviewCount(concert.getReviewCount())
                .build();
    }
}
