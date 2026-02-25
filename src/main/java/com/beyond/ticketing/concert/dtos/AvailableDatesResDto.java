package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AvailableDatesResDto {

    // 공연이 있는 날짜 목록 (캘린더 날짜 강조에 사용)
    private List<LocalDate> availableDates;

    // 날짜(yyyy-MM-dd) → 해당 날짜의 회차 목록 (시간 선택에 사용)
    private Map<String, List<ScheduleSlotDto>> schedulesByDate;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ScheduleSlotDto {
        private Long scheduleId;
        private LocalTime playTime;
        private ConcertScheduleStatus status;
    }
}
