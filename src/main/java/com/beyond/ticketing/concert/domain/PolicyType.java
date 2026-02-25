package com.beyond.ticketing.concert.domain;

import lombok.Getter;

@Getter
public enum PolicyType {
    BASE_PRICE,     // 기본 가격 정책 (기존 PRICE 대체)
    PRESALE,        // 선예매 정책 (팬클럽 인증 등)
    DISCOUNT,       // 할인 정책 (조기예매, 복지할인 등)
    PURCHASE_LIMIT  // 1인당 매수 제한 정책
}
