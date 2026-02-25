package com.beyond.ticketing.concert.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
public class ConcertPolicy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private PolicyType type; // String에서 Enum으로 변경

    @Column(columnDefinition = "TEXT", nullable = false)
    private String config;   // JSON 데이터 저장을 위해 TEXT로 변경
    @ManyToOne
    @JoinColumn(name="concert_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Concert concert;

    public void update(String config) {
        this.config = config;
    }
}
