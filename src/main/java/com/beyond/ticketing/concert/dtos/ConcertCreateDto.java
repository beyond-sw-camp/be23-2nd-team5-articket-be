package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.Status;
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
    private Status status;
    private int ageLimit;
    public Concert toEntity() {
        return Concert.builder()
                .title(this.title)
                .status("DRAFT")
                .ageLimit(this.ageLimit)
                .build();
    }
}
