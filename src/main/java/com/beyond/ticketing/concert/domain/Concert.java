package com.beyond.ticketing.concert.domain;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.seat.domain.SeatMap;
import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
public class Concert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String status;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Member member;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="seat_map_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatMap seatMap;
    private int ageLimit;

    public void publish() {
        if ("PUBLISHED".equals(this.status)) {
            throw new IllegalStateException("이미 게시된 공연입니다.");
        }
        this.status = "PUBLISHED";
    }
}
