package com.beyond.ticketing.common.service;

import com.beyond.ticketing.common.dto.SseMessageDto;
import com.beyond.ticketing.common.register.SseEmitterRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@Slf4j
@Component
public class SseAlarmService implements MessageListener {
    /* *********************** DI 주입 *********************** */
    private final SseEmitterRegistry sseEmitterRegistry;
    private final ObjectMapper objectMapper;
    private final RedisTemplate<String, String> redisTemplate;

    @Autowired
    public SseAlarmService(SseEmitterRegistry sseEmitterRegistry,
                           ObjectMapper objectMapper,
                           @Qualifier("ssePubSub") RedisTemplate<String, String> redisTemplate) {
        this.sseEmitterRegistry = sseEmitterRegistry;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    public void sendMessage(Long receiverId, String eventName, String type, String message, String linkUrl) {
        SseMessageDto dto = SseMessageDto.builder()
                .receiverId(receiverId)
                .eventName(eventName)
                .type(type)
                .message(message)
                .linkUrl(linkUrl)
                .build();

        try {
            String data = objectMapper.writeValueAsString(dto);
            SseEmitter sseEmitter = sseEmitterRegistry.getEmitter(receiverId);
            if (sseEmitter != null) {
                sseEmitter.send(SseEmitter.event().name(eventName).data(data));
                log.info("SSE Sent: {} ({}) to {}", eventName, type, receiverId);
            } else {
                redisTemplate.convertAndSend("sse-alarm-channel", data);
                log.info("Redis Published: {} ({}) to {}", eventName, type, receiverId);
            }
        } catch (IOException e) {
            log.error("Failed to send SSE/Redis message", e);
        }
    }

    // 결제 알림 (일반 사용자)
    public void sendPaymentNotification(Long receiverId, String type, String message, String linkUrl) {
        sendMessage(receiverId, "payment", type, message, linkUrl);
    }

    // 공연 관련 알림 (사용자/주최자)
    public void sendConcertNotification(Long receiverId, String type, String message, String linkUrl) {
        sendMessage(receiverId, "concert", type, message, linkUrl);
    }

    // 어드민 알림
    public void sendAdminNotification(Long receiverId, String type, String message, String linkUrl) {
        sendMessage(receiverId, "admin", type, message, linkUrl);
    }

    // 기존 메서드 호환성 유지
    public void sendPaymentNotification(Long receiverId, String message) {
        sendPaymentNotification(receiverId, "PAYMENT_INFO", message, null);
    }

    public void sendConcertNotification(Long receiverId, String message) {
        sendConcertNotification(receiverId, "CONCERT_INFO", message, null);
    }

    public void sendAdminNotification(Long receiverId, String message) {
        sendAdminNotification(receiverId, "ADMIN_INFO", message, null);
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            SseMessageDto dto = objectMapper.readValue(message.getBody(), SseMessageDto.class);
            SseEmitter sseEmitter = sseEmitterRegistry.getEmitter(dto.getReceiverId());

            if (sseEmitter != null) {
                String data = objectMapper.writeValueAsString(dto);
                sseEmitter.send(SseEmitter.event().name(dto.getEventName()).data(data));
            }
        } catch (IOException e) {
            log.error("Error in onMessage", e);
        }
    }
}
