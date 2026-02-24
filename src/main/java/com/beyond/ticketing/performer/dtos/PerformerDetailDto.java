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
public class PerformerDetailDto {
    private Long id;
    private String name;
    private String profileImgUrl;
    private String description;
    private LocalDate birth;
    private long likeCount;
    private boolean liked;

    public static PerformerDetailDto fromEntity(Performer performer, long likeCount, boolean liked) {
        return PerformerDetailDto.builder()
                .id(performer.getId())
                .name(performer.getName())
                .profileImgUrl(performer.getProfileImgUrl())
                .description(performer.getDescription())
                .birth(performer.getBirth())
                .likeCount(likeCount)
                .liked(liked)
                .build();
    }
}
