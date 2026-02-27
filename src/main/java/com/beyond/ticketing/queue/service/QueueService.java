package com.beyond.ticketing.queue.service;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.queue.dto.QueueEnterResDto;
import com.beyond.ticketing.queue.dto.QueuePositionResDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class QueueService {

    private static final String QUEUE_KEY_PREFIX = "queue:schedule:";
    private static final String ADMITTED_KEY_PREFIX = "queue:admitted:";

    private final RedisTemplate<String, String> rtInventory;
    private final MemberRepository memberRepository;

    @Autowired
    public QueueService(@Qualifier("rtInventory") RedisTemplate<String, String> rtInventory,
                        MemberRepository memberRepository) {
        this.rtInventory = rtInventory;
        this.memberRepository = memberRepository;
    }

    private Member getCurrentMember() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        return memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("등록되지 않은 이메일입니다."));
    }

    /**
     * 대기열 진입 (idempotent: ZADD NX → 이미 있으면 점수 갱신 안 함)
     */
    public QueueEnterResDto enterQueue(Long scheduleId) {
        Member member = getCurrentMember();
        String admittedKey = ADMITTED_KEY_PREFIX + member.getId();

        // 이미 입장 허가된 상태면 즉시 반환 (재진입 불필요 신호)
        String admittedValue = rtInventory.opsForValue().get(admittedKey);
        if (admittedValue != null && admittedValue.equals(scheduleId.toString())) {
            return QueueEnterResDto.builder()
                    .position(0L)
                    .total(0L)
                    .build();
        }

        String queueKey = QUEUE_KEY_PREFIX + scheduleId;
        double score = System.currentTimeMillis();
        String memberId = member.getId().toString();

        // ZADD NX: 이미 있으면 점수 갱신 안 함
        rtInventory.opsForZSet().addIfAbsent(queueKey, memberId, score);

        Long rank = rtInventory.opsForZSet().rank(queueKey, memberId);
        Long total = rtInventory.opsForZSet().size(queueKey);

        long position = (rank != null) ? rank + 1 : 0L;
        long totalCount = (total != null) ? total : 0L;

        return QueueEnterResDto.builder()
                .position(position)
                .total(totalCount)
                .build();
    }

    /**
     * 현재 순번 조회
     */
    public QueuePositionResDto getPosition(Long scheduleId) {
        Member member = getCurrentMember();
        String admittedKey = ADMITTED_KEY_PREFIX + member.getId();
        String queueKey = QUEUE_KEY_PREFIX + scheduleId;
        String memberId = member.getId().toString();

        // 이미 입장 허가된 상태
        String admittedValue = rtInventory.opsForValue().get(admittedKey);
        if (admittedValue != null && admittedValue.equals(scheduleId.toString())) {
            return QueuePositionResDto.builder()
                    .position(0L)
                    .total(0L)
                    .admitted(true)
                    .build();
        }

        Long rank = rtInventory.opsForZSet().rank(queueKey, memberId);
        if (rank == null) {
            throw new IllegalStateException("대기열에 등록되지 않은 사용자입니다.");
        }

        Long total = rtInventory.opsForZSet().size(queueKey);
        long totalCount = (total != null) ? total : 0L;

        return QueuePositionResDto.builder()
                .position(rank + 1)
                .total(totalCount)
                .admitted(false)
                .build();
    }

    /**
     * 스케줄러 호출용: batchSize명 입장 허가
     */
    public List<Long> admitBatch(Long scheduleId, int batchSize) {
        String queueKey = QUEUE_KEY_PREFIX + scheduleId;

        // ZPOPMIN: 가장 낮은 score(먼저 등록된) 순으로 batchSize명 꺼내기
        Set<ZSetOperations.TypedTuple<String>> popped =
                rtInventory.opsForZSet().popMin(queueKey, batchSize);

        List<Long> admittedMemberIds = new ArrayList<>();
        if (popped == null || popped.isEmpty()) {
            return admittedMemberIds;
        }

        for (ZSetOperations.TypedTuple<String> tuple : popped) {
            String memberIdStr = tuple.getValue();
            if (memberIdStr == null) continue;

            String admittedKey = ADMITTED_KEY_PREFIX + memberIdStr;
            rtInventory.opsForValue().set(admittedKey, scheduleId.toString(), Duration.ofSeconds(600));

            try {
                admittedMemberIds.add(Long.parseLong(memberIdStr));
            } catch (NumberFormatException e) {
                log.warn("대기열에서 잘못된 memberId 발견: {}", memberIdStr);
            }
        }

        return admittedMemberIds;
    }

    /**
     * SeatHoldService 게이트용: 입장 토큰 검증
     */
    public void validateAdmission(Long memberId, Long scheduleId) {
        String admittedKey = ADMITTED_KEY_PREFIX + memberId;
        String value = rtInventory.opsForValue().get(admittedKey);
        if (value == null || !value.equals(scheduleId.toString())) {
            throw new IllegalStateException("대기열을 통해 입장해야 합니다.");
        }
    }
}
