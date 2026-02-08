package com.beyond.ticketing.seat.listener;

import com.beyond.ticketing.seat.dto.SeatStatusMessageDto;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
//Redis 키 만료 → 좌석 자동 해제 → WebSocket으로 알림
public class SeatHoldExpireListener implements MessageListener {

    private final SimpMessagingTemplate simpMessagingTemplate;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();
        // 예: SET seat:hold:1 test EX 5
        log.info("좌석 선점 만료: " + expiredKey);

        if (!expiredKey.startsWith("seat:hold:")) {
            return;
        }

        Long seatId = Long.parseLong(
                expiredKey.replace("seat:hold:", "")
        );

        //
        log.info("웹소켓 알림 → /topic/seat seatId={} status=RELEASE", seatId);

        // 선점상태 → 좌석 열림 알리기
        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("RELEASE")
                        .build()
        );
    }
}
