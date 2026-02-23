package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertPolicy;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.domain.ConcertScheduleStatus;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@Transactional
public class ConcertService {
    @Value("${aws.s3.bucket}")
    private String bucket;

    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;
    private final SeatMapRepository seatMapRepository;
    private final ConcertScheduleRepository scheduleRepository;
    private final S3Client s3Client;
    private final ConcertPolicyRepository concertPolicyRepository;

    @Autowired
    public ConcertService(ConcertRepository concertRepository, MemberRepository memberRepository, SeatMapRepository seatMapRepository, ConcertScheduleRepository scheduleRepository, S3Client s3Client, ConcertPolicyRepository concertPolicyRepository) {
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
        this.seatMapRepository = seatMapRepository;
        this.scheduleRepository = scheduleRepository;
        this.s3Client = s3Client;
        this.concertPolicyRepository = concertPolicyRepository;
    }

    // 공연목록
    @Transactional(readOnly = true)
    public Page<ConcertListDto> findAll(Pageable pageable, ConcertListDto dto) {

        Specification<Concert> specification = (Root<Concert> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dto != null) {
                // title 검색 (부분일치)
                if (dto.getTitle() != null && !dto.getTitle().isBlank()) {
                    predicates.add(cb.like(root.get("title"), "%" + dto.getTitle().trim() + "%"));
                }

                // status 필터 (정확일치) - status가 enum이면 타입 맞춰 변환 필요
                if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
                    predicates.add(cb.equal(root.get("status"), dto.getStatus().trim()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Concert> concertPage = concertRepository.findAll(specification, pageable);

        return concertPage.map(ConcertListDto::fromEntity);
    }

    // 공연 등록
    public void save(String email, ConcertOrganizerCreateDto dto) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("회원이 아닙니다. 공연 주최자 회원으로 로그인 해주세요."));

        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId())
                .orElseThrow(() -> new EntityNotFoundException("좌석 배치도가 존재하지 않습니다."));

        // 배치도 상태 검증 (PUBLISHED된 배치도만 선택 가능)
        if (seatMap.getSeatMapStatus() != SeatMapStatus.PUBLISHED) {
            throw new IllegalStateException("선택하신 좌석 배치도로 공연 개최가 불가합니다.");
        }
        concertRepository.save(dto.toEntity(member, seatMap));
    }

    // 공연 수정
    public void update(String principal, Long concertId, ConcertOrganizerUpdateDto dto) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다: " + concertId));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new EntityNotFoundException("공연 수정 권한이 없습니다.");
        }

        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId())
                .orElseThrow(() -> new EntityNotFoundException("좌석맵을 찾을 수 없습니다: " + dto.getSeatMapId()));

        Concert updatedConcert = dto.toEntity(concert, seatMap);
        concertRepository.save(updatedConcert);
    }

    // 공연 목록조회
    @Transactional(readOnly = true)
    public List<ConcertOrganizerListDto> getMyConcerts(String principal) {
        Member member = memberRepository.findByEmail(principal)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));

        List<Concert> concerts = concertRepository.findByMember(member);

        return concerts.stream()
                .map(ConcertOrganizerListDto::from)
                .toList();
    }

    // 공연 상세조회
    @Transactional(readOnly = true)
    public ConcertOrganizerDetailDto getDetail(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다: " + concertId));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new EntityNotFoundException("공연 조회 권한이 없습니다.");
        }

        SeatMap seatMap = seatMapRepository.findById(concert.getSeatMap().getId())
                .orElseThrow(() -> new EntityNotFoundException("좌석맵을 찾을 수 없습니다."));

        return ConcertOrganizerDetailDto.from(concert, seatMap);
    }

    // 공연 게시
    public void publish(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다: " + concertId));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new EntityNotFoundException("공연 게시 권한이 없습니다.");
        }

        concert.publish();
        concertRepository.save(concert);
    }

    // 공연 판매 요약
    @Transactional(readOnly = true)
    public ConcertStatsDto getStats(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연 없음"));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new EntityNotFoundException("조회 권한 없음");
        }

        SeatMap seatMap = concert.getSeatMap();
        Long totalSeats = seatMap.getSectionList().stream()
                .mapToLong(SeatSection::getTotalSeats)
                .sum();

        // 좌석 미생성 상태 → 모두 AVAILABLE 가정
        Long availableSeats = totalSeats;
        Long reservedSeats = 0L;
        Long soldSeats = 0L;
        Double occupancyRate = 0.0;

        return ConcertStatsDto.builder()
                .concertId(concertId)
                .title(concert.getTitle())
                .totalSeats(totalSeats)
                .availableSeats(availableSeats)
                .reservedSeats(reservedSeats)
                .soldSeats(soldSeats)
                .occupancyRate(occupancyRate)
                .build();
    }

    // concertId에 따른 회차 생성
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
                .status(requestDto.getStatus() != null ? requestDto.getStatus() : ConcertScheduleStatus.DRAFT)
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

    // concertId에 따른 회차 수정
    public ConcertScheduleResponseDto updateSchedule(Long scheduleId, ConcertScheduleUpdateRequestDto requestDto) {
        // 1. 스케줄 존재 확인
        ConcertSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회차입니다: " + scheduleId));

        // 2. 기본 정보 업데이트
        schedule.updateSchedule(
                requestDto.getPlayTime(),
                requestDto.getBookingStart(),
                requestDto.getBookingEnd(),
                requestDto.getStatus()
        );

        // 3. 썸네일 이미지 처리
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

        // 4. 디테일 이미지 처리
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

        // 5. 변경사항 저장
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

    // concertId에 따른 정책 추가
    public ConcertPolicyResDto createPolicy(Long concertId, ConcertPolicyCreateDto dto) {
        // 1. 콘서트 존재 확인
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));

        // 2. 중복 정책 방지 (같은 type 이미 있으면 에러)
        if (concertPolicyRepository.existsByConcertIdAndType(concertId, dto.getType())) {
            throw new IllegalArgumentException("이미 동일한 타입의 정책이 등록되어 있습니다: " + dto.getType());
        }

        // 3. ConcertPolicy 엔티티 생성
        ConcertPolicy policy = ConcertPolicy.builder()
                .type(dto.getType())
                .config(dto.getConfig())
                .concert(concert)
                .build();

        policy = concertPolicyRepository.save(policy);

        // 4. DTO 변환
        return ConcertPolicyResDto.builder()
                .id(policy.getId())
                .type(policy.getType())
                .config(policy.getConfig())
                .concertId(concertId)
                .build();
    }
}
