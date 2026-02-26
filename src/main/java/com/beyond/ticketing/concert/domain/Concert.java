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
    
    @Enumerated(EnumType.STRING)
    private ConcertCategory category;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConcertStatus status;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Member member;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="seat_map_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private SeatMap seatMap;
    
    private String thumImgUrl;
    
    private int ageLimit;

    public void publish() {
        if (this.status == ConcertStatus.PUBLISHED) {
            throw new IllegalStateException("이미 게시된 공연입니다.");
        }
        this.status = ConcertStatus.PUBLISHED;
    }

    public void updateThumImgUrl(String thumImgUrl) {
        this.thumImgUrl = thumImgUrl;
    }
}
