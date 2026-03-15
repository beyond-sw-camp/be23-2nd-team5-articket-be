package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.concert.service.ConcertPolicyResolverService;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.dto.SeatStatusMessageDto;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;

@Slf4j
@Service
@Transactional
public class SeatHoldService {
    private final SeatRepository seatRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final SimpMessagingTemplate simpMessagingTemplate;
    private final SseAlarmService sseAlarmService;
    private final ConcertPolicyResolverService concertPolicyResolverService;


    @Value("${seat.hold.ttl:300}")
    private long seatHoldTtl;

    @Autowired
    public SeatHoldService(
            SeatRepository seatRepository,
            MemberRepository memberRepository,
            StringRedisTemplate stringRedisTemplate,
            SimpMessagingTemplate simpMessagingTemplate,
            SseAlarmService sseAlarmService, ConcertPolicyResolverService concertPolicyResolverService
    ) {
        this.seatRepository = seatRepository;
        this.memberRepository = memberRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.sseAlarmService = sseAlarmService;
        this.concertPolicyResolverService = concertPolicyResolverService;
    }

    public void holdSeat(Long seatId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 좌석입니다."));
        Long scheduleId = seat.getSchedule().getId();
        Long concertId = seat.getSchedule().getConcert().getId();
        int maxHoldCount = concertPolicyResolverService.resolvePurchaseLimit(concertId);



        /**
         * KEYS[1] seatKey      : "seat:hold:{seatId}:{memberId}"  - 리스너에서 만료 시 memberId 추출용
         * KEYS[2] memberSetKey : "member:{memberId}:holds:{schduleId}"     - 공연회차별 회원이 선점한 좌석 목록
         * KEYS[3] takenKey     : "seat:taken:{seatId}"             - 좌석 점유 뮤텍스 키 (사용자 무관)
         */
        String seatKey = "seat:hold:" + seatId + ":" + member.getId();
        String memberSetKey = "member:" + member.getId() + ":holds:" + scheduleId;
        String takenKey = "seat:taken:" + seatId;

        String luaScript =
                "local seatKey = KEYS[1] " +
                "local memberSetKey = KEYS[2] " +
                "local takenKey = KEYS[3] " +
                "local memberId = ARGV[1] " +
                "local seatId = ARGV[2] " +
                "local ttl = tonumber(ARGV[3]) " +
                "local maxHoldCount = tonumber(ARGV[4]) " +

                        // 내가 이미 선점한 좌석인지 확인
                "if redis.call('exists', seatKey) == 1 then return -2 end " +
                        // 다른 사용자가 선점했는지 확인 (핵심 뮤텍스 체크)
                "if redis.call('exists', takenKey) == 1 then return 0 end " +
                        // 최대 선점 개수 확인 (2좌석 제한)
                "local holdCount = redis.call('scard', memberSetKey) " +
                "if holdCount >= maxHoldCount then return -1 end " +
                        // 좌석 선점 key 설정 (리스너가 만료 시 memberId 추출)
                "redis.call('set', seatKey, memberId, 'EX', ttl) " +
                        // 좌석 점유 뮤텍스 key 설정 (다른 사용자의 중복 선점 차단)
                "redis.call('set', takenKey, memberId, 'EX', ttl) " +
                        // 회원 보유 좌석 목록에 추가
                "redis.call('sadd', memberSetKey, seatId) " +
                        // 고아 키 방지용 TTL 설정 (Listener 실패 시에도 자동 만료)
                "redis.call('expire', memberSetKey, 3600) " +
                "return 1";

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        Long result = stringRedisTemplate.execute(
                script,
                Arrays.asList(seatKey, memberSetKey, takenKey),
                member.getId().toString(),
                seatId.toString(),
                String.valueOf(seatHoldTtl),
                String.valueOf(maxHoldCount)
        );

        if (result == null) {
            throw new IllegalStateException("좌석 선점 처리 중 오류가 발생했습니다.");
        }
        if (result == -2) {
            throw new IllegalStateException("이미 선점한 좌석입니다.");
        }
        if (result == 0) {
            throw new IllegalStateException("이미 다른 사용자가 선점중인 좌석입니다.");
        }
        if (result == -1) {
            throw new IllegalStateException("최대 " + maxHoldCount + "석까지만 선점 가능합니다.");
        }

        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("HOLD")
                        .build()
        );

        // SSE 알림 발송
        try {
            // 1. 선점 완료 알림
            sseAlarmService.sendConcertNotification(
                    member.getId(),
                    "HOLD_SUCCESS",
                    String.format("좌석이 선점되었습니다. 5분 내에 결제를 완료해 주세요. (좌석: %s)", 
                            seat.getSeatDefinition().getSeatSection().getName() + " " + seat.getSeatDefinition().getSeatNo()),
                    null
            );

        } catch (Exception e) {
            log.error("Failed to send seat hold SSE notification", e);
        }
    }

    // 좌석 선점 해제 (프론트에서 명시적으로 해제 시 호출)
    public void releaseSeat(Long seatId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 좌석입니다."));
        Long scheduleId = seat.getSchedule().getId();

        String seatKey = "seat:hold:" + seatId + ":" + member.getId();
        String memberSetKey = "member:" + member.getId() + ":holds:" + scheduleId;
        String takenKey = "seat:taken:" + seatId;


        /**
         * 원자적 해제: 소유자 확인 → seatKey/takenKey 삭제 → memberSetKey 정리
         * get → delete → remove → size 체크를 하나의 Lua 트랜잭션으로 처리
         */
        String luaScript =
                "local seatKey = KEYS[1] " +
                "local memberSetKey = KEYS[2] " +
                "local takenKey = KEYS[3] " +
                "local memberId = ARGV[1] " +
                "local seatId = ARGV[2] " +
                        // 내가 선점한 좌석인지 재확인 (다중탭 / Race Condition 방지)
                "local holder = redis.call('get', seatKey) " +
                "if holder == false or holder ~= memberId then return 0 end " +

                "redis.call('del', seatKey) " +
                "redis.call('del', takenKey) " +
                "redis.call('srem', memberSetKey, seatId) " +
                "local remaining = redis.call('scard', memberSetKey) " +
                "if remaining == 0 then redis.call('del', memberSetKey) end " +
                "return 1";

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(luaScript);
        script.setResultType(Long.class);

        Long result = stringRedisTemplate.execute(
                script,
                Arrays.asList(seatKey, memberSetKey, takenKey),
                member.getId().toString(),
                seatId.toString()
        );

        // 내 좌석이 아니거나 이미 해제된 경우 WebSocket 알림 없이 종료
        if (result == null || result == 0) {
            return;
        }

        simpMessagingTemplate.convertAndSend(
                "/topic/seat",
                SeatStatusMessageDto.builder()
                        .seatId(seatId)
                        .status("RELEASE")
                        .build()
        );
    }
}
