package com.beyond.ticketing.performer.domain;

import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
@Entity
public class PerformerConcertSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long concertScheduleId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performer_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Performer performer;

    private String casting;

    public void updateCasting(String casting) {
        this.casting = casting;
    }
}
