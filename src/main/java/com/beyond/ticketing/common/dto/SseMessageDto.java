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
    private String eventName; // 알림 종류 (ordered, payment, concert, admin 등)
    private String message;
}
