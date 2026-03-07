package com.beyond.ticketing.seat.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
@Table(name = "seat_section")
public class SeatSection extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;  // 구역 이름 (예: A구역, VIP, 1층 중앙)


    @Column(nullable = false)
    private Integer totalRow;  // 이 섹션의 열 개수

    @Column(nullable = false)
    private Integer seatsPerRow;  // 한 열당 좌석 개수

    @Column(nullable = false)
    @Builder.Default
    private Double xPos = 0.0; // X 좌표 (가로 위치)

    @Column(nullable = false)
    @Builder.Default
    private Double yPos = 0.0; // Y 좌표 (세로 위치)

    @Column(nullable = false)
    @Builder.Default
    private Double rotation = 0.0; // 회전 각도 (0 ~ 360)

    // 열 번호 표시 방향 (left, right, none)
    @Column(length = 10)
    @Builder.Default
    private String rowLabelType = "left";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_map_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatMap seatMap;
    public void updateRowLabelType(String rowLabelType) {
        if (rowLabelType != null) this.rowLabelType = rowLabelType;
    }

    // 좌석 위치 수정 메서드 (null인 경우 기존 값 유지)
    public void updatePosition(Double xPos, Double yPos, Double rotation) {
        if (xPos != null) this.xPos = xPos;
        if (yPos != null) this.yPos = yPos;
        if (rotation != null) this.rotation = rotation;
    }

    // 구역 이름만 수정 (레이아웃 저장 시 사용)
    public void updateName(String name) {
        this.name = name;
    }

    /**
     * 섹션 정보 업데이트 (이름, 색상, 행/열 수만 - 등급은 좌석 단위)
     */
    public void update(String name, Integer totalRow, Integer seatsPerRow) {
        this.name = name;
        this.totalRow = totalRow;
        this.seatsPerRow = seatsPerRow;
    }

    /**
     * 이 섹션의 총 좌석 수 계산
     */
    public int getTotalSeats() {
        return totalRow * seatsPerRow;
    }
}
