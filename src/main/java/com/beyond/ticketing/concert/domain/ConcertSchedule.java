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

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    // 회차 기본 정보 수정
    public void updateSchedule(LocalDateTime playTime, LocalDateTime bookingStart,
                               LocalDateTime bookingEnd, ConcertScheduleStatus status) {
        if (playTime != null) this.playTime = playTime;
        if (bookingStart != null) this.bookingStart = bookingStart;
        if (bookingEnd != null) this.bookingEnd = bookingEnd;
        if (status != null) this.status = status;
    }
}
