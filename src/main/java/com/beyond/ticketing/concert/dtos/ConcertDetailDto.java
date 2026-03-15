package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertDetailDto {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String status;
    private Long seatMapId;
    private String thumImgUrl;
    private List<String> detailImgUrls;
    private VenueDto venue;
    private String priceRange;
    private LocalDateTime ticketingOpenAt;
    private LocalDateTime scheduleStartDate;
    private LocalDateTime scheduleEndDate;
    private Integer durationMinutes;
    private Long bookingCount;
    private Long likeCount;
    private Long reviewCount;
    private int ageLimit;
    private String performanceTimeInfo;
    private String videoUrl;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VenueDto {
        private Long id;
        private String name;
        private String address;
        private Double latitude;
        private Double longitude;
    }
}
