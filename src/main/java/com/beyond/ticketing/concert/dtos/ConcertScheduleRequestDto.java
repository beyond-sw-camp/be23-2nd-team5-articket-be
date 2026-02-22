package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConcertScheduleRequestDto {
    private LocalDateTime playTime;
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;
    private ConcertScheduleStatus status;
    
    private MultipartFile concertThumbImg;
    private List<MultipartFile> concertDetailImgs;
}