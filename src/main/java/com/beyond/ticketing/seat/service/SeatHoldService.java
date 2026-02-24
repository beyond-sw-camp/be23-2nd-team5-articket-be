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

        /**
         * memberId 포함하여 Key값 저장 (리스너에서 memberId 추출하여 사용)
         * 만료 시점에는 DB 조회도 안 하고, Redis 안에도 memberId 정보 따로 저장 안 했고
         * message에는 key 이름만 들어오기 때문
         */
        String seatKey = "seat:hold:" + seatId + ":" + member.getId();
        String memberSetKey = "member:" + member.getId() + ":holds";


        //Redis 동시성 제어 위한 루아스크립트 코드
        String luaScript =
                "local seatKey = KEYS[1] " +
                        "local memberSetKey = KEYS[2] " +
                        "local memberId = ARGV[1] " +
                        "local seatId = ARGV[2] " +
                        "local ttl = tonumber(ARGV[3]) " +

                        // 이미 좌석 선점되어 있는지 확인
                        "if redis.call('exists', seatKey) == 1 then " +
                        "   return 0 " +
                        "end " +

                        // 현재 선점 개수 확인
                        "local holdCount = redis.call('scard', memberSetKey) " +
                        "if holdCount >= 2 then " +
                        "   return -1 " +
                        "end " +

                        /** 좌석 선점 (TTL 적용)
                         *  key : "seat:hold:{seatId}:{memberId}" -> ex) "seat:hold:1:2"
                         *  value : memberId
                         *  (String 타입, get 으로 조회)
                         */
                        "redis.call('set', seatKey, memberId, 'EX', ttl) " +

                        /**
                         * 이 회원이 선점한 좌석 목록 관리
                         *  key : "member:{memberId}:holds" -> ex) "member:2:holds"
                         *  value : ["1","2"]
                         *  (Set 타입, scard 으로 조회시 선점한 좌석수)
                         *  여러좌석 잡으면 value = ["1","2"]
                         */
                        "redis.call('sadd', memberSetKey, seatId) " +
                        "return 1";

        /**
         * Redis에서 실행할 Lua 스크립트 객체 생성
         * <Long> 은 스크립트의 반환 타입
         * Lua에서 return 1 하면 → Java에서 Long 1로 받겠다는 뜻
         */
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        /**
         * Redis에 Lua 스크립트를 실행시키는 부분
         * script -> 위에서 만든 Lua 코드
         * local seatKey -> KEYS[1]
         * local memberSetKey -> KEYS[2]
         * member.getId().toString() -> ARGV[1]
         * seatId.toString() -> ARGV[2]
         * "300" ->ARGV[3]
         */
        Long result = stringRedisTemplate.execute(
                script,
                Arrays.asList(seatKey, memberSetKey),
                member.getId().toString(),
                seatId.toString(),
                "300"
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

        // WebSocket 알림 (프론트에 HOLD 상태 전송)
        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("HOLD")
                        .build()
        );
    }
    //좌석 선점해제 (선점창을 닫았을때 - 프론트에서 쓸 메서드)
    public void releaseSeat(Long seatId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));

        // 동일한 key 형식 사용
        String seatKey = "seat:hold:" + seatId + ":" + member.getId();
        String memberSetKey = "member:" + member.getId() + ":holds";

        // 내가 선점한 좌석인지 재 확인(다중 탭 / 네트워크 문제 / Race Condition 방지)
        String holder = stringRedisTemplate.opsForValue().get(seatKey);
        if (holder == null || !holder.equals(member.getId().toString())) {
            return;
        }

        // 좌석 선점 key 삭제
        stringRedisTemplate.delete(seatKey);
        // Set 안의 값 하나 제거 (key값의 seatId(좌석) 하나 제거)
        stringRedisTemplate.opsForSet().remove(memberSetKey, seatId.toString());

        // Set 안의 값 확인 후 0이면 삭제
        Long remaining = stringRedisTemplate.opsForSet().size(memberSetKey);
        if (remaining != null && remaining == 0) {
            stringRedisTemplate.delete(memberSetKey);
        }

        // WebSocket 알림
        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("RELEASE")
                        .build()
        );
    }
}
