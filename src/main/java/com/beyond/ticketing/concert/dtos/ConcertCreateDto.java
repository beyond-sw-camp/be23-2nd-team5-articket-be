package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertCreateDto {
    private String title;
    private ConcertStatus status;
    private int ageLimit;
    public Concert toEntity() {
        return Concert.builder()
                .title(this.title)
                .status(ConcertStatus.DRAFT)
                .ageLimit(this.ageLimit)
                .build();
    }
}
