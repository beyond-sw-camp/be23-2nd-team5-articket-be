package com.beyond.ticketing.concert.domain;

public enum Status {
    DRAFT, // 초안
    PUBLISHED, // 게시됨 (좌석 미생성)
    READY, // 좌석 생성 완료 (판매 가능)
    CLOSED // 종료
}
