package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.domain.Status;
import com.beyond.ticketing.concert.dtos.ConcertScheduleRequestDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleResponseDto;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
@Transactional
public class ConcertScheduleService {

    @Value("${aws.s3.bucket}")
    private String bucket;

    private final ConcertScheduleRepository scheduleRepository;
    private final ConcertRepository concertRepository;
    private final S3Client s3Client;

    @Autowired
    public ConcertScheduleService(ConcertScheduleRepository scheduleRepository,
                                  ConcertRepository concertRepository,
                                  S3Client s3Client) {
        this.scheduleRepository = scheduleRepository;
        this.concertRepository = concertRepository;
        this.s3Client = s3Client;
    }

    public ConcertScheduleResponseDto createSchedule(Long concertId, ConcertScheduleRequestDto requestDto) {
        // 1. 콘서트 존재 확인
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));

        // 2. 스케줄 생성 & 저장 (이미지 없이 먼저)
        ConcertSchedule schedule = ConcertSchedule.builder()
                .concert(concert)
                .playTime(requestDto.getPlayTime())
                .bookingStart(requestDto.getBookingStart())
                .bookingEnd(requestDto.getBookingEnd())
                .status(requestDto.getStatus() != null ? requestDto.getStatus() : Status.DRAFT)
                .build();

        ConcertSchedule savedSchedule = scheduleRepository.save(schedule);

        // 3. 썸네일 이미지 업로드
        if (requestDto.getConcertThumbImg() != null && !requestDto.getConcertThumbImg().isEmpty()) {
            String thumbUrl = uploadS3Image(savedSchedule.getId(), requestDto.getConcertThumbImg(), "thumb");
            savedSchedule.updateThumbImageUrl(thumbUrl);
        }

        // 4. 디테일 이미지들 업로드
        if (requestDto.getConcertDetailImgs() != null && !requestDto.getConcertDetailImgs().isEmpty()) {
            for (MultipartFile detailImg : requestDto.getConcertDetailImgs()) {
                if (detailImg != null && !detailImg.isEmpty()) {
                    String detailUrl = uploadS3Image(savedSchedule.getId(), detailImg, "detail");
                    savedSchedule.addDetailImageUrl(detailUrl);  // 이제 안전!
                }
            }
        }

        // 5. 변경사항 저장
        scheduleRepository.save(savedSchedule);

        log.info("콘서트 스케줄 생성 완료: concertId={}, scheduleId={}, status={}",
                concertId, savedSchedule.getId(), savedSchedule.getStatus());

        return toResponseDto(savedSchedule);
    }

    private String uploadS3Image(Long scheduleId, MultipartFile image, String imageType) {
        String fileName = String.format("concert-schedule-%d-%s-%s-%s",
                scheduleId, imageType, UUID.randomUUID(), image.getOriginalFilename());

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(fileName)
                .contentType(image.getContentType())
                .build();

        try {
            s3Client.putObject(request, RequestBody.fromBytes(image.getBytes()));
        } catch (IOException e) {
            log.error("S3 업로드 실패: fileName={}, error={}", fileName, e.getMessage());
            throw new RuntimeException("이미지 업로드 실패", e);
        }

        return s3Client.utilities()
                .getUrl(builder -> builder.bucket(bucket).key(fileName))
                .toExternalForm();
    }

    private ConcertScheduleResponseDto toResponseDto(ConcertSchedule schedule) {
        return ConcertScheduleResponseDto.builder()
                .id(schedule.getId())
                .playTime(schedule.getPlayTime())
                .bookingStart(schedule.getBookingStart())
                .bookingEnd(schedule.getBookingEnd())
                .status(schedule.getStatus())
                .concertThumbImgUrl(schedule.getConcertThumbImgUrl())
                .build();
    }
}
