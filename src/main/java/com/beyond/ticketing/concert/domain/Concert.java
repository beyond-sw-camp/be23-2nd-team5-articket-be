package com.beyond.ticketing.concert.domain;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.seat.domain.SeatMap;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Formula;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    
    @ElementCollection
    @CollectionTable(name = "concert_detail_images", joinColumns = @JoinColumn(name = "concert_id"))
    @Column(name = "detail_img_url")
    @Builder.Default
    private List<String> detailImgUrls = new ArrayList<>();
    
    private int ageLimit;

    @Formula("(SELECT COUNT(*) FROM user_concert uc WHERE uc.concert_id = id AND uc.is_liked = true)")
    private Long likeCount;

    @Formula("(SELECT COUNT(*) FROM user_concert uc WHERE uc.concert_id = id AND uc.review_content IS NOT NULL)")
    private Long reviewCount;

    @Formula("(SELECT COUNT(*) FROM order_detail od JOIN seat s ON od.seat_id = s.id JOIN concert_schedule cs ON s.schedule_id = cs.id WHERE cs.concert_id = id)")
    private Long bookingCount;

    @Formula("(SELECT MIN(cs.play_time) FROM concert_schedule cs WHERE cs.concert_id = id)")
    private LocalDateTime scheduleStartDate;

    @Formula("(SELECT MAX(cs.play_time) FROM concert_schedule cs WHERE cs.concert_id = id)")
    private LocalDateTime scheduleEndDate;

    @Formula("(SELECT MIN(cs.booking_start) FROM concert_schedule cs WHERE cs.concert_id = id)")
    private LocalDateTime ticketingOpenAt;

    // 사용자 화면에서만 숨기는 상태
    public void hide() {
        this.status = ConcertStatus.HIDDEN;
    }

    // 숨김 해제 시 현재 회차 상태에 맞는 공연 상태로 복원
    public void unhide(ConcertStatus status) {
        this.status = status;
    }

    public void updateStatus(ConcertStatus status) {
        this.status = status;
    }

    public void updateThumImgUrl(String thumImgUrl) {
        this.thumImgUrl = thumImgUrl;
    }

    public void updateDetailImgUrls(List<String> detailImgUrls) {
        this.detailImgUrls = detailImgUrls;
    }
}
