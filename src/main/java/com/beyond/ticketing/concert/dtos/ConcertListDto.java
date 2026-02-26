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
    private Long id;
    private String title;
    private String name; // title 대체 필드
    private String category;
    private String status;
    private ConcertMemberResDto concertMemberResDto;
    private ConcertSeatMapResDto concertSeatMapResDto;
    private int ageLimit;

    // 추가된 필드
    private String venueName;              // 공연장명
    private Integer scheduleCount;         // 회차 수
    private LocalDateTime scheduleStartDate;   // 첫 공연일
    private LocalDateTime scheduleEndDate;     // 마지막 공연일
    private String thumImgUrl;             // 공연 썸네일 이미지 URL
    
    // 검색용 필터 필드 (클라이언트에서 보낼 때 사용)
    private String keyword;
    private List<String> categories;
    private List<String> regions;
    private LocalDateTime filterStartDate;
    private LocalDateTime filterEndDate;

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
