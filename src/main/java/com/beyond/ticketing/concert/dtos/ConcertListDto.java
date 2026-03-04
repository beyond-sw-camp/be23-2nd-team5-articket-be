package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertListDto {
    // [응답 필드]
    private Long id;
    private String title;
    private String name; // title 대체 필드
    private String category;
    private String status;
    private int ageLimit;
    private String thumImgUrl; // 공연 썸네일
    private String venueName;  // 공연장명
    private String region;     // 지역 (sido 정보: 서울, 경기 등)
    private Integer scheduleCount; // 총 회차 수
    private LocalDateTime scheduleStartDate; // 첫 공연일
    private LocalDateTime scheduleEndDate;   // 마지막 공연일
    private Long likeCount;
    private Long reviewCount;
    private Long bookingCount;
    private ConcertMemberResDto concertMemberResDto;
    private ConcertSeatMapResDto concertSeatMapResDto;

    // [요청/필터 파라미터]
    private String keyword;           // 검색어 (title)
    private List<String> categories;  // 다중 장르
    private List<String> regions;     // 다중 지역
    private LocalDateTime filterStartDate; // 필터 시작일
    private LocalDateTime filterEndDate;   // 필터 종료일

    public static ConcertListDto fromEntity(Concert concert) {
        if (concert == null) return null;

        return ConcertListDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .name(concert.getTitle())
                .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                .status(concert.getStatus() != null ? concert.getStatus().toString() : null)
                .ageLimit(concert.getAgeLimit())
                .thumImgUrl(concert.getThumImgUrl())
                .scheduleStartDate(concert.getScheduleStartDate())
                .scheduleEndDate(concert.getScheduleEndDate())
                .likeCount(concert.getLikeCount())
                .reviewCount(concert.getReviewCount())
                .bookingCount(concert.getBookingCount())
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
