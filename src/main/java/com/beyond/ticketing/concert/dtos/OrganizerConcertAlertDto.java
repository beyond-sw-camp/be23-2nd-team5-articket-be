package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 주최자 대시보드에서 공연 단위로
 * 오픈 예정 / 마감 임박 공연을 표시하기 위한 DTO
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizerConcertAlertDto {
    private Long concertId;
    private String concertTitle;

    /**
     * 해당 공연에서 가장 빠른 대상 회차 시각
     * 오픈 예정 공연: 가장 빠른 READY 회차
     * 마감 임박 공연: 가장 빠른 OPEN 회차
     */
    private LocalDateTime nextPlayTime;

    /**
     * 대상 상태 회차 수
     * 같은 공연에 READY/OPEN 회차가 여러 개인 경우 개수 표시 가능
     */
    private Long scheduleCount;

    private Long totalSeats;
    private Long remainingSeats;
    private Double bookingRate;

    private String thumImgUrl;
    private Integer ageLimit;
}
