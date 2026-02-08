package com.beyond.ticketing.seat.domain;

public enum SeatMapStatus {
    DRAFT,  //작성중(관리자만)
    PUBLISHED,  //사용 가능
    ARCHIVED    //사용 안함(과거 이력)
}