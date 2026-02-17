package com.beyond.ticketing.concert.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "concert_schedule")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
public class ConcertSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime playTime;

    @Column(nullable = false)
    private LocalDateTime bookingStart;

    private LocalDateTime bookingEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private String concertThumbImgUrl;

    @ElementCollection
    @CollectionTable(name = "concert_detail_images", joinColumns = @JoinColumn(name = "schedule_id"))
    @Column(name = "detail_img_url")
    @Builder.Default
    private List<String> concertDetailImgUrls = new ArrayList<>();

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    // 썸네일 업데이트
    public void updateThumbImageUrl(String thumbUrl) {
        this.concertThumbImgUrl = thumbUrl;
    }

    // 디테일 이미지 추가 (List에 추가)
    public void addDetailImageUrl(String detailUrl) {
        if (this.concertDetailImgUrls == null) {
            this.concertDetailImgUrls = new ArrayList<>();
        }
        this.concertDetailImgUrls.add(detailUrl);
    }

    // 디테일 이미지 전체 업데이트 (기존 삭제 후 새로 추가)
    public void updateDetailImageUrls(List<String> detailUrls) {
        if (this.concertDetailImgUrls == null) {
            this.concertDetailImgUrls = new ArrayList<>();
        }
        this.concertDetailImgUrls.clear();
        if (detailUrls != null) {
            this.concertDetailImgUrls.addAll(detailUrls);
        }
    }

    // 디테일 이미지 특정 URL 제거
    public void removeDetailImageUrl(String detailUrl) {
        this.concertDetailImgUrls.remove(detailUrl);
    }
}
