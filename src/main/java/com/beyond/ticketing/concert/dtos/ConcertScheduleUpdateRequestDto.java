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
public class ConcertScheduleUpdateRequestDto {
    private LocalDateTime playTime;
    private LocalDateTime bookingStart;
    private LocalDateTime bookingEnd;
    private ConcertScheduleStatus status;
    
    // 새 이미지 파일들 (null이면 기존 이미지 유지)
    private MultipartFile newThumbImg;
    private List<MultipartFile> newDetailImgs;
}
