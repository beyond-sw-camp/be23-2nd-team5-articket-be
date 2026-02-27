package com.beyond.ticketing.queue.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueEnterResDto {
    private long position;  // 1-based 순번 (0 = 이미 입장 허가됨)
    private long total;     // 현재 대기열 총원
}
