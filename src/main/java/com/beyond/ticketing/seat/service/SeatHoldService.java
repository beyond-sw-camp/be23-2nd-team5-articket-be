package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.dto.SeatStatusMessageDto;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

//루아스크립트 적용위한 import
import org.springframework.data.redis.core.script.DefaultRedisScript;
import java.util.Arrays;
import java.util.List;


@Service
@Transactional
public class SeatHoldService {
    private final SeatRepository seatRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final SimpMessagingTemplate simpMessagingTemplate;

    @Autowired
    public SeatHoldService(SeatRepository seatRepository, MemberRepository memberRepository, StringRedisTemplate stringRedisTemplate, SimpMessagingTemplate simpMessagingTemplate) {
        this.seatRepository = seatRepository;
        this.memberRepository = memberRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.simpMessagingTemplate = simpMessagingTemplate;
    }
    //좌석 선점
    public void holdSeat(Long seatId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 좌석입니다."));

        String seatKey = "seat:hold:" + seatId;
        String countKey = "member:" + member.getId() + ":holdCount";

        //Redis 동시성 제어 위한 루아스크립트 코드
        String luaScript =
                "local seatKey = KEYS[1] " +
                        "local countKey = KEYS[2] " +
                        "local memberId = ARGV[1] " +
                        "local ttl = tonumber(ARGV[2]) " +

                        "if redis.call('exists', seatKey) == 1 then " +
                        " return 0 " +
                        "end " +

                        "local count = redis.call('get', countKey) " +
                        "if count and tonumber(count) >= 2 then " +
                        " return -1 " +
                        "end " +

                        "redis.call('set', seatKey, memberId, 'EX', ttl) " +
                        "local newCount = redis.call('incr', countKey) " +
                        "redis.call('expire', countKey, ttl) " +

                        "return newCount";

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        List<String> keys = Arrays.asList(seatKey, countKey);

        Long result = stringRedisTemplate.execute(
                script,
                keys,
                member.getId().toString(),
                "300"   // 5분 = 300초
        );

        // 결과 처리
        if (result == null) {
            throw new IllegalStateException("좌석 선점 처리 중 오류가 발생했습니다.");
        }

        if (result == 0) {
            throw new IllegalStateException("이미 다른 사용자가 선점중인 좌석입니다.");
        }

        if (result == -1) {
            throw new IllegalStateException("최대 2좌석까지만 선점 가능합니다.");
        }

        // WebSocket 알림
        simpMessagingTemplate.convertAndSend("/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("HOLD")
                        .build());
    }
    //좌석 선점해제 (선점창을 닫았을때 - 프론트에서 쓸 메서드)
    public void releaseSeat(Long seatId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));

        String seatKey = "seat:hold:" + seatId;
        String countKey = "member:" + member.getId() + ":holdCount";

        // 내가 선점한 좌석인지 재 확인(다중 탭 / 네트워크 문제 / Race Condition 방지)
        String holder = stringRedisTemplate.opsForValue().get(seatKey);
        if (holder == null || !holder.equals(member.getId().toString())) {
            return;
        }

        // 좌석 선점 key 삭제
        stringRedisTemplate.delete(seatKey);

        // holdCount 감소
        Long count = stringRedisTemplate.opsForValue().decrement(countKey);
        if (count <= 0) {
            stringRedisTemplate.delete(countKey);
        }

        // WebSocket 알림
        simpMessagingTemplate.convertAndSend("/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("RELEASE")
                        .build());
    }
}
