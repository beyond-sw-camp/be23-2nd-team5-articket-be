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
public class RecommendationKeywordResDto {
    private List<KeywordItem> keywords;

    public enum KeywordType { PERFORMER, CONCERT, GENRE, TRENDING }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KeywordItem {
        private KeywordType type;
        private String id; // ID는 문자열로 통일 (Genre 등 대응)
        private String label;
    }
}
