package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.PolicyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertPolicyResDto {
    private Long id;
    private PolicyType type;
    private String config;
    private Long concertId;
}
