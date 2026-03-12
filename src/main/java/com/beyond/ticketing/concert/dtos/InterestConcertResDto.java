package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 나의 공연 비서 - 공연 중심(Concert-centric) 응답 DTO.
 *
 * <p>변경 전: 회차(ConcertSchedule) 단위로 카드가 노출되어 같은 공연이 회차 수만큼 중복 출력.
 * <p>변경 후: 공연(Concert) 단위로 카드가 하나만 출력되고,
 *            하단에 내가 팔로우한 아티스트 태그(matchedPerformers)가 붙음.
 *            클릭 시 상세 페이지에서 원하는 회차를 선택하도록 유도.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterestConcertResDto {

    private Long concertId;
    private String concertTitle;
    private String posterUrl;
    private String category;
    private LocalDateTime scheduleStartDate;
    private LocalDateTime scheduleEndDate;
    private String status;

    /** 내가 좋아요한 공연 여부 */
    private boolean liked;

    /**
     * 이 공연에 출연하는 나의 팔로우 아티스트 목록 (공연 레벨 캐스팅 기준).
     * 비어 있으면 좋아요를 통해 추천된 공연.
     */
    private List<MatchedPerformer> matchedPerformers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MatchedPerformer {
        private Long id;
        private String name;
        private String profileImgUrl;
        private String roleName;
    }
}