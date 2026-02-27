package com.beyond.ticketing.queue.controller;

import com.beyond.ticketing.common.dto.ApiResponseDto;
import com.beyond.ticketing.queue.dto.QueueEnterResDto;
import com.beyond.ticketing.queue.dto.QueuePositionResDto;
import com.beyond.ticketing.queue.service.QueueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/queue")
public class QueueController {

    private final QueueService queueService;

    @Autowired
    public QueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    // 대기열 진입
    @PostMapping("/schedule/{scheduleId}")
    public ResponseEntity<ApiResponseDto<QueueEnterResDto>> enterQueue(@PathVariable Long scheduleId) {
        QueueEnterResDto result = queueService.enterQueue(scheduleId);
        return ResponseEntity.ok(ApiResponseDto.ok(result));
    }

    // 현재 순번 조회
    @GetMapping("/schedule/{scheduleId}/position")
    public ResponseEntity<ApiResponseDto<QueuePositionResDto>> getPosition(@PathVariable Long scheduleId) {
        QueuePositionResDto result = queueService.getPosition(scheduleId);
        return ResponseEntity.ok(ApiResponseDto.ok(result));
    }
}
