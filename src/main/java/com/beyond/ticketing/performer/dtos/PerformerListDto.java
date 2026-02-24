package com.beyond.ticketing.performer.dtos;

import com.beyond.ticketing.performer.domain.Performer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformerListDto {
    private Long id;
    private String name;
    private String profileImgUrl;

    public static PerformerListDto fromEntity(Performer performer) {
        return PerformerListDto.builder()
                .id(performer.getId())
                .name(performer.getName())
                .profileImgUrl(performer.getProfileImgUrl())
                .build();
    }
}
