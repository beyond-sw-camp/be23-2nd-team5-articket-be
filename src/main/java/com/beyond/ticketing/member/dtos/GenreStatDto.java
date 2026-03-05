package com.beyond.ticketing.member.dtos;

import com.beyond.ticketing.concert.domain.ConcertCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GenreStatDto {
    private ConcertCategory category;
    private String categoryLabel;
    private Long count;
    private Double percentage;
}
