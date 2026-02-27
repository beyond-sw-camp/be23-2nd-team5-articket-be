package com.beyond.ticketing.payment.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderSearchDto {
    private Long memberId;
    private String schedule;
    private Integer period;
}
