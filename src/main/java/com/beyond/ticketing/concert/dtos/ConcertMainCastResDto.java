package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertPerformer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 공연 레벨 메인 캐스트 응답 DTO.
 * "이 공연에 출연하는 아티스트 목록" 표시에 사용.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertMainCastResDto {
    private Long performerId;
    private String performerName;
    private String profileImgUrl;
    private String roleName;

    public static ConcertMainCastResDto fromEntity(ConcertPerformer cp) {
        return ConcertMainCastResDto.builder()
                .performerId(cp.getPerformer().getId())
                .performerName(cp.getPerformer().getName())
                .profileImgUrl(cp.getPerformer().getProfileImgUrl())
                .roleName(cp.getRoleName())
                .build();
    }
}