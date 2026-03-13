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
public class InterestScheduleResDto {
    private Long scheduleId;
    private String concertTitle;
    private LocalDateTime startAt;
    private List<MatchedInterest> matchedInterests;
    private String status;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MatchedInterest {
        private String type; // PERFORMER, CONCERT
        private String name;
        private String imgUrl;
    }
}
