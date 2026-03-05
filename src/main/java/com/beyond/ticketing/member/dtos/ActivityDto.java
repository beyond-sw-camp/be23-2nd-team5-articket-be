package com.beyond.ticketing.member.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ActivityDto {
    private String type; // BOOKING, LIKE, REVIEW
    private String typeLabel;
    private Long concertId;
    private String concertTitle;
    private LocalDateTime createdAt;
}
