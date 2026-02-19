package com.beyond.ticketing.seat.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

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

    @Column(length = 7)
    private String displayColor;  // UI 표시용 색상 (예: #FF5733)

    @Column(nullable = false)
    private Integer totalRow;  // 이 섹션의 열 개수

    @Column(nullable = false)
    private Integer seatsPerRow;  // 한 열당 좌석 개수

    // 등급(grade)은 구역이 아니라 좌석(SeatDefinition) 단위로 관리
    // → 같은 구역(A구역) 안에도 VIP, R, S 등 여러 등급이 공존 가능
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_map_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatMap seatMap;

    /**
     * 섹션 정보 업데이트 (이름, 색상, 행/열 수만 - 등급은 좌석 단위)
     */
    public void update(String name, String displayColor, Integer totalRow, Integer seatsPerRow) {
        this.name = name;
        this.displayColor = displayColor;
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
