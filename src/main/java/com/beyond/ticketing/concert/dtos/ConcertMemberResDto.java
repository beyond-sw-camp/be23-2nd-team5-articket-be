package com.beyond.ticketing.concert.dtos;

import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertMemberResDto {
    private Long id;
    private String nickName;
}
