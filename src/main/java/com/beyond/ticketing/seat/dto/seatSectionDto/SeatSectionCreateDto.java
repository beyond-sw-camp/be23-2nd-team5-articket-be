package com.beyond.ticketing.seat.dto.seatSectionDto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
/**
 * 좌석 섹션 생성 DTO
 */
public class SeatSectionCreateDto {
    @NotBlank(message = "섹션 이름은 필수입니다")
    private String name;  // 구역 이름 (예: A구역, VIP, 1층 중앙)

    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "색상은 #RRGGBB 형식이어야 합니다")
    private String displayColor;  // UI 표시용 색상 (예: #FF5733)

    @NotNull(message = "열 개수는 필수입니다")
    @Min(value = 1, message = "열 개수는 1 이상이어야 합니다")
    private Integer totalRow;  // 이 섹션의 열 개수

    @NotNull(message = "한 열당 좌석 개수는 필수입니다")
    @Min(value = 1, message = "한 열당 좌석 개수는 1 이상이어야 합니다")
    private Integer seatsPerRow;  // 한 열당 좌석 개수

    private Double xPos;
    private Double yPos;
    private Double rotation;

    /**
     * 구역 생성 시 새로 만들어지는 모든 좌석에 일괄 적용할 등급.
     * 구역(섹션) 엔티티에는 저장하지 않고, SeatDefinition 생성 시에만 사용.
     * 생성 후 관리자가 좌석별로 등급을 다르게 수정 가능 (같은 구역 안에 VIP, R, S 혼재)
     */
    @NotBlank(message = "좌석 초기 등급은 필수입니다")
    private String initialGrade;

    public SeatSection toEntity(SeatMap seatMap) {
        return SeatSection.builder()
                .name(this.name)
                .displayColor(this.displayColor)
                .totalRow(this.totalRow)
                .seatsPerRow(this.seatsPerRow)
                .seatMap(seatMap)
                .xPos(this.xPos != null ? this.xPos : 0.0)
                .yPos(this.yPos != null ? this.yPos : 0.0)
                .rotation(this.rotation != null ? this.rotation : 0.0)
                .build();
    }

}
