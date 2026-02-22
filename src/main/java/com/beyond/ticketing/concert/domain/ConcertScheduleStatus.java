package com.beyond.ticketing.concert.domain;

public enum ConcertScheduleStatus {
    DRAFT,   // 스케줄 등록 상태
    READY,   // 예매오픈 30일 전 (공연 정보 공개)
    OPEN,    // 예매 가능
    CLOSED   // 예매 마감
}