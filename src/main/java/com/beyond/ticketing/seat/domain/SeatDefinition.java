package com.beyond.ticketing.seat.domain;

import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
@Entity

public class SeatDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer rowNo;

    @Column(nullable = false)
    private Integer seatNo;

    @Column(nullable = false)
    private String gradeDefault;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_section_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatSection seatSection;

    /**
     * 좌석 등급 업데이트
     */
    public void updateGrade(String grade) {
        this.gradeDefault = grade;
    }

}