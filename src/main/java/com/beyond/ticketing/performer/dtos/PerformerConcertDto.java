package com.beyond.ticketing.performer.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformerConcertDto {
    private Long id;
    private String title;
    private String thumbImgUrl;
}
