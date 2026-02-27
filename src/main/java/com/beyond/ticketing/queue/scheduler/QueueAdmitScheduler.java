package com.beyond.ticketing.queue.scheduler;

import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.queue.service.QueueService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class QueueAdmitScheduler {

    private final ConcertScheduleRepository concertScheduleRepository;
    private final QueueService queueService;
    private final SseAlarmService sseAlarmService;

    @Value("${queue.admit.batch-size:100}")
    private int batchSize;

    @Autowired
    public QueueAdmitScheduler(ConcertScheduleRepository concertScheduleRepository,
                               QueueService queueService,
                               SseAlarmService sseAlarmService) {
        this.concertScheduleRepository = concertScheduleRepository;
        this.queueService = queueService;
        this.sseAlarmService = sseAlarmService;
    }

    @Scheduled(fixedDelay = 3000)
    public void admitWaitingUsers() {
        List<ConcertSchedule> openSchedules =
                concertScheduleRepository.findByStatus(ConcertScheduleStatus.OPEN);

        for (ConcertSchedule schedule : openSchedules) {
            try {
                List<Long> admittedMemberIds = queueService.admitBatch(schedule.getId(), batchSize);
                for (Long memberId : admittedMemberIds) {
                    sseAlarmService.sendMessage(memberId, "queue_admitted", schedule.getId().toString());
                    log.info("Queue admitted: memberId={}, scheduleId={}", memberId, schedule.getId());
                }
            } catch (Exception e) {
                log.error("대기열 처리 오류 (scheduleId={}): {}", schedule.getId(), e.getMessage(), e);
            }
        }
    }
}
