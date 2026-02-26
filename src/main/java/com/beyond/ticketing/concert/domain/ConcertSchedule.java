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
    @Column(nullable = false)
    private LocalDateTime bookingEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConcertScheduleStatus status;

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

    // 회차 기본 정보 수정
    public void updateSchedule(LocalDateTime playTime, LocalDateTime bookingStart,
                               LocalDateTime bookingEnd, ConcertScheduleStatus status) {
        if (playTime != null) this.playTime = playTime;
        if (bookingStart != null) this.bookingStart = bookingStart;
        if (bookingEnd != null) this.bookingEnd = bookingEnd;
        if (status != null) this.status = status;
    }

    // 이미지 경로에서 파일명 추출
    public String extractFileNameFromUrl(String imageUrl) {
        if (imageUrl == null) return null;
        return imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
    }

    // 썸네일 URL 변경 (기존 삭제 후 신규 설정)
    public void changeThumbImageUrl(String newThumbUrl) {
        // 기존 S3 파일 삭제는 Service에서 처리
        this.concertThumbImgUrl = newThumbUrl;
    }

    // 디테일 이미지 전체 교체 (기존 삭제 후 신규 설정)
    public void replaceDetailImages(List<String> newDetailUrls) {
        // 기존 S3 파일 삭제는 Service에서 처리
        if (this.concertDetailImgUrls == null) {
            this.concertDetailImgUrls = new ArrayList<>();
        }
        this.concertDetailImgUrls.clear();
        if (newDetailUrls != null) {
            this.concertDetailImgUrls.addAll(newDetailUrls);
        }
    }

}
