package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.domain.OrderStatus;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ConcertScheduleStatusScheduler {

    private final ConcertScheduleRepository scheduleRepository;
    private final OrderRepository orderRepository;
    private final SseAlarmService sseAlarmService;

    @Autowired
    public ConcertScheduleStatusScheduler(ConcertScheduleRepository scheduleRepository, OrderRepository orderRepository, SseAlarmService sseAlarmService) {
        this.scheduleRepository = scheduleRepository;
        this.orderRepository = orderRepository;
        this.sseAlarmService = sseAlarmService;
    }

    /**
     * cron = "0 * * * * *" -> 매 분 0초마다 실행 (1분 주기)
     * 1분마다 체크
     */
    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void updateScheduleStatuses() {
        LocalDateTime now = LocalDateTime.now();

        updateReady(now);
        updateOpen(now);
        updateClosed(now);

        // 콘서트 전체 상태 동기화
        syncConcertStatuses();

        // 관람 완료 알림 (매 시 정각 근처에 한 번만 실행되도록 하거나, 별도 스케줄로 분리 가능)
        if (now.getMinute() == 0) {
            notifyReviewableConcerts(now);
        }
    }

    // 관람 완료 후 리뷰 권장 알림
    @Transactional(readOnly = true)
    public void notifyReviewableConcerts(LocalDateTime now) {
        // 공연 종료 후 1시간 이내인 회차들을 찾음 (playTime 기준, 실제 종료시간은 playTime + duration 이지만 playTime 기준으로 1시간 경과 시점으로 가정)
        LocalDateTime start = now.minusHours(1).withMinute(0).withSecond(0);
        LocalDateTime end = now.withMinute(0).withSecond(0);

        List<ConcertSchedule> finishedSchedules = scheduleRepository.findByPlayTimeBetween(start, end);

        for (ConcertSchedule s : finishedSchedules) {
            try {
                List<Ordering> orders = orderRepository.findByScheduleId(s.getId());
                Set<Long> memberIds = orders.stream()
                        .filter(o -> o.getStatus() == OrderStatus.PAID)
                        .map(o -> o.getMember().getId())
                        .collect(Collectors.toSet());

                for (Long memberId : memberIds) {
                    sseAlarmService.sendConcertNotification(
                            memberId,
                            "REVIEW_INVITATION",
                            String.format("'%s' 공연은 즐거우셨나요? 후기를 남겨주세요!", s.getConcert().getTitle()),
                            "/concerts/" + s.getConcert().getId() + "/reviews"
                    );
                }
            } catch (Exception e) {
                log.error("Failed to send review invitation SSE", e);
            }
        }
    }

    private void syncConcertStatuses() {
        scheduleRepository.updateConcertStatusToAvailable();
        scheduleRepository.updateConcertStatusToUpcoming();
        scheduleRepository.updateConcertStatusToClosed();
    }

    // 1. 예매 오픈 30일 전이 된 공연을 READY(오픈 예정) 상태로 전환
    @Transactional
    public void updateReady(LocalDateTime now) {
        LocalDateTime readyTargetTime = now.plusDays(30);
        scheduleRepository.updateStatusToReady(readyTargetTime);
    }

    // 2. 예매 오픈 시간이 된 공연을 OPEN 상태로 전환
    @Transactional
    public void updateOpen(LocalDateTime now) {
        scheduleRepository.updateStatusToOpen(now);
    }

    // 3. 예매 마감 시간이 지난 공연을 CLOSED(예매 마감) 상태로 전환
    @Transactional
    public void updateClosed(LocalDateTime now) {
        scheduleRepository.updateStatusToClosed(now);
    }

    /**
     * 스케쥴러 테스트용 코드
     * 윗 부분 주석처리후 아래 코드로 테스트 가능
     *
     */
//    // 테스트용: "10초마다" 실행
//    @Scheduled(cron = "*/10 * * * * *")
//    @Transactional
//    public void updateScheduleStatuses() {
//        LocalDateTime now = LocalDateTime.now();
//
//        // 1. [DRAFT -> READY] : 예매 시작 "2분 전"이면 READY로 변경
//        LocalDateTime readyTargetTime = now.plusMinutes(2);
//        int readyCount = scheduleRepository.updateStatusToReady(readyTargetTime);
//        if (readyCount > 0) {
//            log.info(" [TEST] 예매 오픈 2분 전! (READY) 전환 완료: {} 건", readyCount);
//        }
//
//        // 2. [READY -> OPEN] : 예매 시간이 되면 OPEN으로 변경
//        int openCount = scheduleRepository.updateStatusToOpen(now);
//        if (openCount > 0) {
//            log.info(" [TEST] 예매 시작! (OPEN) 전환 완료: {} 건", openCount);
//        }
//
//        // 3. [OPEN -> CLOSED] : 예매 마감 시간이 지나면 CLOSED로 변경
//        int closedCount = scheduleRepository.updateStatusToClosed(now);
//        if (closedCount > 0) {
//            log.info(" [TEST] 예매 마감! (CLOSED) 전환 완료: {} 건", closedCount);
//        }
//    }

    /**
     * 테스트 방법
     * 콘서트 스케쥴 생성시 좌석(SEAT) 생성
     * POSTMAN - Concert Schedule - 1. 회차 추가 + 좌석(Seat) 생성(ORGANIZER)
     * BODY 부분 schedule
     * {
     *   "playTime": "2026-03-05T19:00:00",         --- 공연날짜 (이 날짜 겹치는 스케줄 있으면 에러 발생)
     *   "bookingStart": "2026-02-23T11:03:00",     --- 예매날짜 시간 ex)현재시간 11시면 11시 3분으로
     *   "bookingEnd": "2026-02-23T11:05:00",       --- 예매종료날짜 시간 ex) 11시 5분으로
     *   "status": "DRAFT"
     * }
     * 
     * 1. 게시되면 DRAFT 상태
     * 2. bookingStart시간 2분전이 되면 READY 상태로 변경
     * 3. bookingStart시간이 되면 OPEN 상태로 변경
     * 4. bookingEnd시간이 되면 CLOSED 상태로 변경
     */

}