package com.beyond.ticketing.seat.dto.seatMapDto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
import com.beyond.ticketing.venue.domain.Venue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 배치도 생성 시 섹션 정보를 함께 받는 DTO
 * 관리자가 배치도와 섹션을 한 번에 생성할 때 사용
 * sections 리스트는 1개 이상 선택 가능 (빈 리스트도 가능 - 나중에 섹션 추가 가능)
 */
public class
SeatMapWithSectionsCreateDto {
    @NotNull(message = "공연장 ID는 필수입니다")
    private Long venueId;  // 공연장 ID

    @NotBlank(message = "배치도 이름은 필수입니다")
    private String name;   // 배치도 이름

    @Valid
    private List<SeatSectionCreateDto> sections;  // 섹션 리스트 (1개 또는 여러 개)

    public SeatMap toEntity(Venue venue, Long version){
        return SeatMap.builder()
                .name(this.name)
                .version(version)
                .seatMapStatus(SeatMapStatus.DRAFT)
                .venue(venue)
                .build();
    }
}
