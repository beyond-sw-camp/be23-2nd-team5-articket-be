package com.beyond.ticketing.concert.domain;

public enum PolicyType {
    PRICE,          // 가격 정책
    PURCHASE_LIMIT, // 1인당 구매 제한
    DISCOUNT        // 할인 정책 (추후 확장용)
}