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
    private String type;
    private String config;
    @ManyToOne
    @JoinColumn(name="concert_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Concert concert;
}
