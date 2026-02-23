package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.PolicyType;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import jakarta.validation.constraints.NotBlank;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertPolicyCreateDto {

    @NotNull(message = "정책 타입은 필수입니다.")
    private PolicyType type;
    @NotBlank(message = "설정값은 필수입니다.")
    private String config;
}
