package com.beyond.ticketing.seat.domain;

import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
@Entity
public class SeatDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long section;
    private String seatRow;
    private Long seatNumber;
    private Long gradeDefault;

//    @ManyToOne
//    @JoinColumn(name="seat_map_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
//    private SeatMap seatMap;

}