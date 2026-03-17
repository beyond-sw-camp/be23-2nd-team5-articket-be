package com.beyond.ticketing.concert.domain;

public enum ConcertStatus {
    DRAFT,      // 임시 저장 (비공개)
    UPCOMING,   // 예매 오픈 대기 (공연 정보 공개, 예매 불가)
    AVAILABLE,  // 예매 가능
    CLOSED,      // 예매 마감 (모든 스케줄 종료)
    HIDDEN      // (공연) 사용자 화면 숨김
    }
