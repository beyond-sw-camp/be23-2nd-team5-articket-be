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

    public void sendMessage(Long receiverId, String eventName, String message) {
        SseMessageDto dto = SseMessageDto.builder()
                .receiverId(receiverId)
                .eventName(eventName)
                .message(message)
                .build();

        try {
            String data = objectMapper.writeValueAsString(dto);
            SseEmitter sseEmitter = sseEmitterRegistry.getEmitter(receiverId);
            if (sseEmitter != null) {
                sseEmitter.send(SseEmitter.event().name(eventName).data(data));
                log.info("SSE Sent: {} to {}", eventName, receiverId);
            } else {
                redisTemplate.convertAndSend("sse-alarm-channel", data);
                log.info("Redis Published: {} to {}", eventName, receiverId);
            }
        } catch (IOException e) {
            log.error("Failed to send SSE/Redis message", e);
        }
    }

    // 결제 알림 (일반 사용자)
    public void sendPaymentNotification(Long receiverId, String message) {
        sendMessage(receiverId, "payment", message);
    }

    // 공연 관련 알림 (사용자/주최자)
    public void sendConcertNotification(Long receiverId, String message) {
        sendMessage(receiverId, "concert", message);
    }

    // 어드민 알림
    public void sendAdminNotification(Long receiverId, String message) {
        sendMessage(receiverId, "admin", message);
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
