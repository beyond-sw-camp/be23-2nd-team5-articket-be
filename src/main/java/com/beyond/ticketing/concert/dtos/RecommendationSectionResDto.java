package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationSectionResDto {
    private List<SectionItem> sections;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SectionItem {
        private String title;
        private SectionType type;
        private List<ConcertListDto> concerts;
    }

    public enum SectionType {
        // 로그인용
        USER_GENRE,     // 내 취향 장르 추천
        USER_ARTIST,    // 내 관심 아티스트 공연 추천
        TRENDING,       // 인기 급상승 키워드

        // 비로그인용
        HOT_CONCERT,    // 지금 가장 핫한 공연
        RANDOM_GENRE,   // 오늘의 장르 추천
        REALTIME_RANKING // 실시간 예매 랭킹
    }
}
