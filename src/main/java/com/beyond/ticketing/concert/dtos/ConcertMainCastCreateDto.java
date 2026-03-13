package com.beyond.ticketing.concert.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConcertMainCastCreateDto {
    @NotNull(message = "아티스트 ID는 필수입니다.")
    private Long performerId;
    private String roleName; // 예: "주연", "조연", "특별출연" (선택)
}