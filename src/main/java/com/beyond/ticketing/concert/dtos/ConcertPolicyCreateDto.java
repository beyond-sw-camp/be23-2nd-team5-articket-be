package com.beyond.ticketing.concert.dtos;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertPolicyCreateDto {
    @NotBlank
    private String type;
    @NotBlank
    private String config;
}
