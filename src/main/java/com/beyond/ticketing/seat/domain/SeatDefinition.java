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

    // true: 실제 좌석, false: 통로(빈 공간)
    @Column(nullable = false)
    @Builder.Default
    private Boolean isVisible = true;

    /**
     * 좌석 등급 업데이트
     */
    public void updateGrade(String grade) {
        this.gradeDefault = grade;
    }
    
    /**
     * 좌석 등급 및 사용여부 업데이트 
     */
    public void updateLayout(String grade, Boolean isVisible) {
        if (grade != null) this.gradeDefault = grade;
        if (isVisible != null) this.isVisible = isVisible;
    }
}