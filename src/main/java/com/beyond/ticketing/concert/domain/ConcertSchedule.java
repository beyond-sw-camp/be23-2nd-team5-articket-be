package com.beyond.ticketing.concert.domain;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
public class ConcertSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime playTime;
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;

    @Enumerated(EnumType.STRING)
    private Status status;
//    private MultipartFile concert_thum_img_url;
//    private MultipartFile concert_detail_img_url;
}
