package com.beyond.ticketing.seat.listener;

import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.dto.SeatStatusMessageDto;
import com.beyond.ticketing.seat.repository.SeatRepository;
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

    public SeatHoldExpireListener(
            SimpMessagingTemplate simpMessagingTemplate,
            StringRedisTemplate stringRedisTemplate,
            SeatRepository seatRepository
    ) {
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
        this.seatRepository = seatRepository;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        /**
         Redis가 전달한 만료된 key 이름을 문자열로 꺼냄
         */
        String expiredKey = message.toString();
        log.info("좌석 선점 만료: ", expiredKey);

        if (!expiredKey.startsWith("seat:hold:")) {
            return;
        }

        // key를 : 기준으로 분리
        String[] parts = expiredKey.split(":");
        if (parts.length < 4) {
            return;
        }

        Long seatId;
        try {
            seatId = Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            return;
        }
        String memberId = parts[3];

        // 좌석 점유 뮤텍스 키 명시적 삭제 (seat:hold 만료 후 tiny race condition 방지)
        stringRedisTemplate.delete("seat:taken:" + seatId);

        Seat seat = seatRepository.findById(seatId).orElse(null);
        if (seat != null && seat.getSchedule() != null && seat.getSchedule().getId() != null) {
            Long scheduleId = seat.getSchedule().getId();

            // 회원이 선점한 좌석들을 담은 Set Key 생성
            String memberSetKey = "member:" + memberId + ":holds:" + scheduleId;

            // Set 안의 값 하나 제거 (message로 전달된 key값의 seatId(좌석) 하나 제거)
            stringRedisTemplate.opsForSet().remove(memberSetKey, seatId.toString());

            // Set 안의 값 확인 후 0이면 삭제
            Long remaining = stringRedisTemplate.opsForSet().size(memberSetKey);
            if (remaining != null && remaining == 0) {
                stringRedisTemplate.delete(memberSetKey);
            }
        }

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