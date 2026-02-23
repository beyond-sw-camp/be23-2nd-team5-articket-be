package com.beyond.ticketing.seat.domain;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
@Entity
public class Seat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long price;
    private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeatStatus seatStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_definition_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatDefinition seatDefinition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private ConcertSchedule schedule;

    public void updateStatus(SeatStatus seatStatus) {
        this.seatStatus = seatStatus;
    }

    public boolean isReserved() {
        return seatStatus == SeatStatus.SOLD;
    }

    public long getPrice() {
        return price;
    }
}