package com.beyond.ticketing.seat.domain;

public enum SeatMapStatus {
    DRAFT,  // 작성중(관리자만) - 수정 가능
    PUBLISHED,  //사용 가능 - 수정 불가
    ARCHIVED    //사용 안함(과거 이력) - 조회만 가능

}