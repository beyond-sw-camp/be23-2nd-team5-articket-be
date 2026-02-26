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
import java.util.List;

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

    @Builder.Default
    private Double xPos = 0.0;

    @Builder.Default
    private Double yPos = 0.0;

    @Builder.Default
    private Double rotation = 0.0;

    @Builder.Default
    private String shape = "RECTANGLE";

    @Builder.Default
    private String rowLabelType = "left";  // 열 번호 표시 방향 (left, right, none)

    /**
     * 구역 생성 시 새로 만들어지는 모든 좌석에 일괄 적용할 등급.
     * 구역(섹션) 엔티티에는 저장하지 않고, SeatDefinition 생성 시에만 사용.
     * 생성 후 관리자가 좌석별로 등급을 다르게 수정 가능 (같은 구역 안에 VIP, R, S 혼재)
     *
     * rules가 없으면 initialGrade 사용 (기본 동작)
     * rules가 있으면 initialGrade는 무시됨
     */
    @Builder.Default
    private String initialGrade = "C";

    /**
     * 좌석별 등급/사용여부 규칙 (선택)
     * rules가 있으면 이를 사용해서 좌석 생성
     * rules가 없으면 initialGrade로 모든 좌석 통일
     */
    @Builder.Default
    private List<SeatRule> rules = null;

    /**
     * 좌석 생성 규칙 (행/열 범위별로 등급과 사용여부 지정)
     */
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    public static class SeatRule {
        private String rows;      // "1-3" 형식 (1행부터 3행까지)
        private String cols;      // "1-10" 형식 (1열부터 10열까지)
        private String grade;     // 등급 (예: "VIP", "R", "S" 또는 null/빈문자열이면 통로)
        private Boolean visible;  // true: 사용, false: 미사용
    }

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
                .shape(this.shape != null ? this.shape : "RECTANGLE")
                .rowLabelType(this.rowLabelType != null ? this.rowLabelType : "left")
                .build();
    }

}

