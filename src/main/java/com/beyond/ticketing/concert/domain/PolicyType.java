package com.beyond.ticketing.concert.domain;

import lombok.Getter;

@Getter
public enum PolicyType {
    BASE_PRICE,     // 기본 가격 정책 (기존 PRICE 대체)
    PURCHASE_LIMIT  // 1인당 매수 제한 정책
}
