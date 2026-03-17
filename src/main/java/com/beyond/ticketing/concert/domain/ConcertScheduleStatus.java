package com.beyond.ticketing.concert.domain;

public enum ConcertScheduleStatus {
    DRAFT,   // 스케줄 등록 상태 (비공개)
    READY,   // 예매 오픈 전부터 30일사이 (공연 정보 공개, 예매 불가)
    OPEN,    // 예매 가능
    CLOSED   // 예매 마감
}
