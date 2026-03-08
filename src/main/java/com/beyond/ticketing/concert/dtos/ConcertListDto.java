package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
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
public class ConcertListDto {
    // --- 응답 데이터 (프론트 노출용) ---
    private Long id;
    private String title;
    private String category;
    private String status;
    private String thumImgUrl;
    private String venueName;
    private String region;              // 지역 (서울, 부산 등)
    private LocalDateTime scheduleStartDate;
    private LocalDateTime scheduleEndDate;
    private LocalDateTime ticketingOpenAt;
    private Integer scheduleCount;      // 총 회차 수
    private Long bookingCount;          // 예매수 (인기순 정렬용)
    private Long reviewCount;           // 리뷰수
    private Long likeCount;             // 좋아요수
    private Integer ageLimit;           // 관람연령

    // --- 요청 파라미터 (검색/필터용) ---
    private String keyword;
    private List<String> categories;
    private List<String> regions;
    private String statusFilter; // 필드 중복 방지를 위해 검색용 status 필드명 변경 고려 (여기서는 status 그대로 사용)
    private LocalDateTime filterStartDate;
    private LocalDateTime filterEndDate;

    public static ConcertListDto fromEntity(Concert concert) {
        String venueName = null;
        String region = null;
        
        if (concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null) {
            venueName = concert.getSeatMap().getVenue().getName();
            if (concert.getSeatMap().getVenue().getVenueAddress() != null) {
                region = concert.getSeatMap().getVenue().getVenueAddress().getSido();
            }
        }

        return ConcertListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                .status(concert.getStatus() != null ? concert.getStatus().name() : null)
                .thumImgUrl(concert.getThumImgUrl())
                .venueName(venueName)
                .region(region)
                .scheduleStartDate(concert.getScheduleStartDate())
                .scheduleEndDate(concert.getScheduleEndDate())
                .ticketingOpenAt(concert.getTicketingOpenAt())
                .bookingCount(concert.getBookingCount() != null ? concert.getBookingCount() : 0L)
                .reviewCount(concert.getReviewCount() != null ? concert.getReviewCount() : 0L)
                .likeCount(concert.getLikeCount() != null ? concert.getLikeCount() : 0L)
                .ageLimit(concert.getAgeLimit())
                .build();
    }
}
