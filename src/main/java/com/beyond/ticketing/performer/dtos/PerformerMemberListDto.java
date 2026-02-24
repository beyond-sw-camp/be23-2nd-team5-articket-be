package com.beyond.ticketing.performer.dtos;

import com.beyond.ticketing.performer.domain.PerformerMember;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PerformerMemberListDto {
    private Long id; // PerformerMember ID
    private Long performerId;
    private String performerName;
    private String performerProfileImgUrl;
    private String performerDescription;
    private Long memberId;

    public static PerformerMemberListDto fromEntity(PerformerMember performerMember) {
        return PerformerMemberListDto.builder()
                .id(performerMember.getId())
                .performerId(performerMember.getPerformer().getId())
                .performerName(performerMember.getPerformer().getName())
                .performerProfileImgUrl(performerMember.getPerformer().getProfileImgUrl())
                .performerDescription(performerMember.getPerformer().getDescription())
                .memberId(performerMember.getMember().getId())
                .build();
    }
}
