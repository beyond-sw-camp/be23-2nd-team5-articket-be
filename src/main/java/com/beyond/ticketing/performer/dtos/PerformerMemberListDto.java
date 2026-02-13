package com.beyond.ticketing.performer.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class PerformerMemberListDto {
    private Long performerId;
    private Long memberId;
}
