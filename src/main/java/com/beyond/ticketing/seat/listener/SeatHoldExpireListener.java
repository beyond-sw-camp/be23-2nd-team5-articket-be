package com.beyond.ticketing.seat.listener;

import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.dto.SeatStatusMessageDto;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.common.service.SseAlarmService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
//Redis 키 만료 → 좌석 자동 해제 → WebSocket으로 알림
public class SeatHoldExpireListener implements MessageListener {

    private final SimpMessagingTemplate simpMessagingTemplate;
    private final StringRedisTemplate stringRedisTemplate;
    private final SeatRepository seatRepository;
    private final SseAlarmService sseAlarmService;

    public SeatHoldExpireListener(
            SimpMessagingTemplate simpMessagingTemplate,
            StringRedisTemplate stringRedisTemplate,
            SeatRepository seatRepository,
            SseAlarmService sseAlarmService
    ) {
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
        this.seatRepository = seatRepository;
        this.sseAlarmService = sseAlarmService;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        /**
         Redis가 전달한 만료된 key 이름을 문자열로 꺼냄
         */
        String expiredKey = message.toString();
        log.info("Redis Key Expired: {}", expiredKey);

        if (expiredKey.startsWith("seat:hold:warn:")) {
            handleHoldWarning(expiredKey);
            return;
        }

        if (expiredKey.startsWith("seat:hold:")) {
            handleHoldExpire(expiredKey);
        }
    }

    private void handleHoldWarning(String expiredKey) {
        // seat:hold:warn:{seatId}:{memberId}
        String[] parts = expiredKey.split(":");
        if (parts.length < 5) return;

        try {
            Long seatId = Long.parseLong(parts[3]);
            Long memberId = Long.parseLong(parts[4]);

            Seat seat = seatRepository.findById(seatId).orElse(null);
            if (seat != null) {
                sseAlarmService.sendConcertNotification(
                        memberId,
                        "HOLD_EXPIRING_SOON",
                        String.format("선점하신 좌석의 결제 제한 시간이 2분 남았습니다. (좌석: %s)", 
                                seat.getSeatDefinition().getSeatSection().getName() + " " + seat.getSeatDefinition().getSeatNo()),
                        null
                );
            }
        } catch (Exception e) {
            log.error("Error handling hold warning SSE", e);
        }
    }

    private void handleHoldExpire(String expiredKey) {
        // seat:hold:{seatId}:{memberId}
        String[] parts = expiredKey.split(":");
        if (parts.length < 4) return;

        Long seatId;
        try {
            seatId = Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            return;
        }
        Long memberId;
        try {
            memberId = Long.parseLong(parts[3]);
        } catch (NumberFormatException e) {
            return;
        }

        // 좌석 점유 뮤텍스 키 명시적 삭제 (seat:hold 만료 후 tiny race condition 방지)
        stringRedisTemplate.delete("seat:taken:" + seatId);
        // 혹시 남아있을 수 있는 경고 키 삭제
        stringRedisTemplate.delete("seat:hold:warn:" + seatId + ":" + memberId);

        Seat seat = seatRepository.findById(seatId).orElse(null);
        if (seat != null) {
            if (seat.getSchedule() != null && seat.getSchedule().getId() != null) {
                Long scheduleId = seat.getSchedule().getId();
                String memberSetKey = "member:" + memberId + ":holds:" + scheduleId;
                stringRedisTemplate.opsForSet().remove(memberSetKey, seatId.toString());
                Long remaining = stringRedisTemplate.opsForSet().size(memberSetKey);
                if (remaining != null && remaining == 0) {
                    stringRedisTemplate.delete(memberSetKey);
                }
            }

            // SSE 알림: 선점 만료 알림
            sseAlarmService.sendConcertNotification(
                    memberId,
                    "HOLD_EXPIRED",
                    String.format("좌석 선점 시간이 만료되어 해제되었습니다. (좌석: %s)", 
                            seat.getSeatDefinition().getSeatSection().getName() + " " + seat.getSeatDefinition().getSeatNo()),
                    null
            );
        }

        // 선점상태 → 좌석 열림 알리기 (WebSocket)
        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("RELEASE")
                        .build()
        );
    }
}