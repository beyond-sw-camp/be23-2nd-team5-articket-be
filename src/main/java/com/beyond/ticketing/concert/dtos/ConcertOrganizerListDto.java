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
    private String category;
    private java.time.LocalDateTime scheduleStartDate;
    private java.time.LocalDateTime scheduleEndDate;
    private Long bookingCount;
    private Long likeCount;
    private Long reviewCount;

    public static ConcertOrganizerListDto from(Concert concert) {
        return ConcertOrganizerListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .status(concert.getStatus())
                .ageLimit(concert.getAgeLimit())
                .seatMapId(concert.getSeatMap() != null ? concert.getSeatMap().getId() : null)
                .seatMapName(concert.getSeatMap() != null ? concert.getSeatMap().getName() : null)
                .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                .scheduleStartDate(concert.getScheduleStartDate())
                .scheduleEndDate(concert.getScheduleEndDate())
                .bookingCount(concert.getBookingCount())
                .likeCount(concert.getLikeCount())
                .reviewCount(concert.getReviewCount())
                .build();
    }
}
