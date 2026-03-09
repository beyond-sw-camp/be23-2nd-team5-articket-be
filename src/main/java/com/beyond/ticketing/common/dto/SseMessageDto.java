package com.beyond.ticketing.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SseMessageDto {
    private Long receiverId;
    private Long senderId;
    private String eventName; // 알림 채널 (ordered, payment, concert, admin 등)
    private String type;      // 세부 알림 종류 (PAYMENT_SUCCESS, REFUND_SUCCESS 등)
    private String message;
    private String linkUrl;   // 알림 클릭 시 이동할 경로
}
