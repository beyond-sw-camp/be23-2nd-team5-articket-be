package com.beyond.ticketing.concert.service;


import com.beyond.ticketing.concert.domain.*;
import com.beyond.ticketing.concert.dtos.ConcertScheduleRequestDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleResponseDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleUpdateRequestDto;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatStatus;
import com.beyond.ticketing.seat.dto.seatDto.SeatResDto;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class ConcertScheduleService {

    @Value("${aws.s3.bucket}")
    private String bucket;

    private final ConcertScheduleRepository scheduleRepository;
    private final ConcertRepository concertRepository;
    private final ConcertPolicyRepository concertPolicyRepository;
    private final SeatDefinitionRepository seatDefinitionRepository;
    private final SeatRepository seatRepository;
    private final ObjectMapper objectMapper;
    private final S3Client s3Client;

    @Autowired
    public ConcertScheduleService(
            ConcertScheduleRepository scheduleRepository,
            ConcertRepository concertRepository, ConcertPolicyRepository concertPolicyRepository, SeatDefinitionRepository seatDefinitionRepository, SeatRepository seatRepository, ObjectMapper objectMapper,
            S3Client s3Client) {
        this.scheduleRepository = scheduleRepository;
        this.concertRepository = concertRepository;
        this.concertPolicyRepository = concertPolicyRepository;
        this.seatDefinitionRepository = seatDefinitionRepository;
        this.seatRepository = seatRepository;
        this.objectMapper = objectMapper;
        this.s3Client = s3Client;
    }
    
    // 스케줄 생성
    public ConcertScheduleResponseDto createSchedule(Long concertId, ConcertScheduleRequestDto requestDto) {
        // 1. 콘서트 존재 확인
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 공연입니다."));

        // 2. 공연 정책 등록 여부 검증 (가격 정책(PRICE)이 있는지 검증)
        ConcertPolicy pricePolicy = concertPolicyRepository.findByConcertIdAndType(concertId, PolicyType.PRICE)
                .orElseThrow(() -> new IllegalStateException("해당 공연의 가격 정책이 등록되지 않았습니다. " +
                        "스케줄을 생성하기 전에 반드시 가격 정책을 먼저 등록해주세요."));

        // 3. 스케줄(날짜) 중복 검증 메서드 호출 (하루에 1개 공연만 가능)
        Long seatMapId = concert.getSeatMap().getId();
        validateScheduleOverlap(seatMapId, requestDto.getPlayTime(), null);
        
        // 4. 스케줄 생성 & 저장 (이미지 없이 먼저)
        ConcertSchedule schedule = ConcertSchedule.builder()
                .concert(concert)
                .playTime(requestDto.getPlayTime())
                .bookingStart(requestDto.getBookingStart())
                .bookingEnd(requestDto.getBookingEnd())
                .status(requestDto.getStatus() != null ? requestDto.getStatus() : ConcertScheduleStatus.DRAFT)
                .build();

        ConcertSchedule savedSchedule = scheduleRepository.save(schedule);

        /**
        * 5. 검증된 정책으로 실제 좌석(Seat) 매핑 및 생성 로직
        */
        // String으로 저장된 JSON을 Map 객체로 변환
        Map<String, Long> priceMap;
        try {
            priceMap = objectMapper.readValue(pricePolicy.getConfig(), new TypeReference<Map<String, Long>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("가격 정책에 문자가 섞여 있거나 형식이 맞지 않습니다. 가격은 숫자만 입력해야 합니다.");
        }

        // 배치도의 모든 좌석 틀(SeatDefinition) 불러오기
        List<SeatDefinition> definitions = seatDefinitionRepository.findBySeatMapId(seatMapId);

        // 6. 분리해둔 좌석 생성 메서드 호출 (아래에 정의)
        createSeats(savedSchedule, definitions, priceMap);

        // 7. 썸네일 이미지 업로드
        if (requestDto.getConcertThumbImg() != null && !requestDto.getConcertThumbImg().isEmpty()) {
            String thumbUrl = uploadS3Image(savedSchedule.getId(), requestDto.getConcertThumbImg(), "thumb");
            savedSchedule.updateThumbImageUrl(thumbUrl);
        }

        // 8. 디테일 이미지들 업로드
        if (requestDto.getConcertDetailImgs() != null && !requestDto.getConcertDetailImgs().isEmpty()) {
            for (MultipartFile detailImg : requestDto.getConcertDetailImgs()) {
                if (detailImg != null && !detailImg.isEmpty()) {
                    String detailUrl = uploadS3Image(savedSchedule.getId(), detailImg, "detail");
                    savedSchedule.addDetailImageUrl(detailUrl);  // 이제 안전!
                }
            }
        }

        // 9. 변경사항 저장
        scheduleRepository.save(savedSchedule);
        scheduleRepository.flush();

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
                .concertDetailImgUrls(schedule.getConcertDetailImgUrls() != null ?
                        schedule.getConcertDetailImgUrls() : new ArrayList<>())
                .build();
    }

    // 스케줄 수정
    public ConcertScheduleResponseDto updateSchedule(Long scheduleId, ConcertScheduleUpdateRequestDto requestDto) {
        // 1. 스케줄 존재 확인
        ConcertSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 스케쥴입니다: "));

        /**
         * 2. 스케줄(날짜) 중복 검증 로직
         * 수정이므로 자신의 스케줄 ID 전달
          */
        Long seatMapId = schedule.getConcert().getSeatMap().getId();
        validateScheduleOverlap(seatMapId, requestDto.getPlayTime(), scheduleId);

        // 3. 기본 정보 업데이트
        schedule.updateSchedule(
                requestDto.getPlayTime(),
                requestDto.getBookingStart(),
                requestDto.getBookingEnd(),
                requestDto.getStatus()
        );

        // 4. 썸네일 이미지 처리 (Product 로직 참조)
        if (requestDto.getNewThumbImg() != null && !requestDto.getNewThumbImg().isEmpty()) {
            // 기존 썸네일 삭제
            if (schedule.getConcertThumbImgUrl() != null) {
                String oldThumbFileName = schedule.extractFileNameFromUrl(schedule.getConcertThumbImgUrl());
                if (oldThumbFileName != null) {
                    s3Client.deleteObject(builder -> builder.bucket(bucket).key(oldThumbFileName));
                    log.info("기존 썸네일 삭제: {}", oldThumbFileName);
                }
            }

            // 신규 썸네일 업로드
            String newThumbFileName = "schedule-" + scheduleId + "-thumb-" + UUID.randomUUID() + "-" + requestDto.getNewThumbImg().getOriginalFilename();
            String newThumbUrl = uploadS3ImageWithCustomName(scheduleId, requestDto.getNewThumbImg(), newThumbFileName);
            schedule.changeThumbImageUrl(newThumbUrl);
        }

        // 5. 디테일 이미지 처리
        if (requestDto.getNewDetailImgs() != null && !requestDto.getNewDetailImgs().isEmpty()) {
            // 기존 디테일 이미지들 삭제
            if (schedule.getConcertDetailImgUrls() != null) {
                for (String oldDetailUrl : schedule.getConcertDetailImgUrls()) {
                    String oldDetailFileName = schedule.extractFileNameFromUrl(oldDetailUrl);
                    if (oldDetailFileName != null) {
                        s3Client.deleteObject(builder -> builder.bucket(bucket).key(oldDetailFileName));
                        log.info("기존 디테일 이미지 삭제: {}", oldDetailFileName);
                    }
                }
            }

            // 신규 디테일 이미지들 업로드
            List<String> newDetailUrls = new ArrayList<>();
            for (MultipartFile newDetailImg : requestDto.getNewDetailImgs()) {
                if (newDetailImg != null && !newDetailImg.isEmpty()) {
                    String newDetailFileName = "schedule-" + scheduleId + "-detail-" + UUID.randomUUID() + "-" + newDetailImg.getOriginalFilename();
                    String newDetailUrl = uploadS3ImageWithCustomName(scheduleId, newDetailImg, newDetailFileName);
                    newDetailUrls.add(newDetailUrl);
                }
            }
            schedule.replaceDetailImages(newDetailUrls);
        }

        // 6. 변경사항 저장
        ConcertSchedule updatedSchedule = scheduleRepository.save(schedule);
        scheduleRepository.flush();

        log.info("콘서트 스케줄 수정 완료: scheduleId={}, status={}", scheduleId, updatedSchedule.getStatus());

        return toResponseDto(updatedSchedule);
    }

    // 파일명 커스텀 헬퍼 메서드
    private String uploadS3ImageWithCustomName(Long scheduleId, MultipartFile image, String customFileName) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(customFileName)
                .contentType(image.getContentType())
                .build();

        try {
            s3Client.putObject(request, RequestBody.fromBytes(image.getBytes()));
        } catch (IOException e) {
            log.error("S3 업로드 실패: fileName={}, error={}", customFileName, e.getMessage());
            throw new RuntimeException("이미지 업로드 실패", e);
        }

        return s3Client.utilities()
                .getUrl(builder -> builder.bucket(bucket).key(customFileName))
                .toExternalForm();
    }

    @Transactional(readOnly = true)
    public Page<ConcertScheduleResponseDto> getSchedulesByConcertId(Long concertId, Pageable pageable) {
        concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));

        return scheduleRepository.findByConcertIdWithFetch(concertId, pageable)
                .map(this::toResponseDto);
    }

    // 스케줄 중복 확인 메서드
    private void validateScheduleOverlap(Long seatMapId, LocalDateTime playTime, Long excludeScheduleId) {

        LocalDateTime startOfDay = playTime.toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = playTime.toLocalDate().atTime(LocalTime.MAX);

        // 조회하는 스케줄(excludeScheduleId)을 제외하고 중복 대관이 있는지 확인
        boolean isBooked = scheduleRepository.existsSchedules(
                seatMapId, startOfDay, endOfDay, excludeScheduleId
        );

        if (isBooked) {
            throw new IllegalStateException("해당 공연장(배치도)은 선택하신 날짜(" + playTime.toLocalDate() + ")에 이미 예약된 일정이 있습니다.");
        }
    }


    // 좌석(Seat) 일괄 생성 메서드
    private void createSeats(ConcertSchedule schedule, List<SeatDefinition> definitions, Map<String, Long> priceMap) {

        List<Seat> seats = definitions.stream()
                .map(def -> {
                    String gradeName = def.getGradeDefault(); // 예: "VIP석", "스탠딩A"
                    Long seatPrice = priceMap.get(gradeName); // 주최자가 정한 가격표에서 매핑

                    // 관리자가 배치도에 적어둔 등급이 주최자의 가격표에 누락되었을 경우 확인
                    if (seatPrice == null) {
                        throw new IllegalStateException("가격 정책에 [" + gradeName + "] 등급의 가격이 설정되어 있지 않습니다.");
                    }
                    return Seat.builder()
                            .schedule(schedule)
                            .seatDefinition(def)
                            .seatStatus(SeatStatus.AVAILABLE)
                            .price(seatPrice) // 매핑된 가격
                            .version(0L)      // 낙관적 락 버전 초기화
                            .build();
                })
                .collect(Collectors.toList());

        // Batch Insert로 수만 개의 좌석을 빠르게 저장
        seatRepository.saveAll(seats);

        log.info("Seat 생성 완료");
    }

    // 좌석 조회
    @Transactional(readOnly = true)
    public List<SeatResDto> findSeatsBySchedule(Long scheduleId) {

        // 1. 스케줄 존재 여부 확인
        scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 공연 날짜입니다 "));

        // 2. 해당 스케줄의 모든 좌석을 N+1 없이 한 번에 조회
        List<Seat> seats = seatRepository.findByScheduleIdWithDetails(scheduleId);

        // 3. DTO로 변환하여 반환
        return seats.stream()
                .map(SeatResDto::fromEntity)
                .collect(Collectors.toList());
    }
}
