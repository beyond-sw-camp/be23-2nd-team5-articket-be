package com.beyond.ticketing.performer.dtos;

import com.beyond.ticketing.performer.domain.PerformerConcertSchedule;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformerCastingResDto {
    private Long performerId;
    private String performerName;
    private String profileImgUrl;
    private String casting;

    public static PerformerCastingResDto fromEntity(PerformerConcertSchedule pcs) {
        return PerformerCastingResDto.builder()
                .performerId(pcs.getPerformer().getId())
                .performerName(pcs.getPerformer().getName())
                .profileImgUrl(pcs.getPerformer().getProfileImgUrl())
                .casting(pcs.getCasting())
                .build();
    }
}
