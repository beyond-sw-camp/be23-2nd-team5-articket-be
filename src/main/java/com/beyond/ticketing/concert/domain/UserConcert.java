package com.beyond.ticketing.concert.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import com.beyond.ticketing.member.domain.Member;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;

@Entity
@Table(name = "user_concert")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Builder
@ToString(exclude = {"member", "concert"})
public class UserConcert extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Min(1) @Max(5)
    @Column(columnDefinition = "TINYINT DEFAULT NULL")
    private Integer rating;           // 평점 (1~5)

    @Column(columnDefinition = "VARCHAR(1000)")
    private String reviewContent;     // 후기

    @Builder.Default
    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isLiked = false;  // 좋아요

    public void toggleLike() {
        this.isLiked = !this.isLiked;
    }

    public void updateReview(Integer rating, String reviewContent) {
        this.rating = rating;
        this.reviewContent = reviewContent;
    }
}
