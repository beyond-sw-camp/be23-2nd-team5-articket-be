package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BulkScheduleCreateDto {

    // 여러 날짜+시간 목록 (각각 독립적인 ConcertSchedule로 생성됨)
    private List<LocalDateTime> playTimes;

    // 모든 회차에 공통으로 적용되는 예매 기간
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;

    // 초기 상태 (null이면 DRAFT로 자동 설정)
    private ConcertScheduleStatus status;
}
