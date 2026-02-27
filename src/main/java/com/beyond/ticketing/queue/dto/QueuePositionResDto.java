package com.beyond.ticketing.queue.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueuePositionResDto {
    private long position;    // 1-based 순번 (0 = 입장 허가됨)
    private long total;
    private boolean admitted; // true면 좌석 선택 가능
}
