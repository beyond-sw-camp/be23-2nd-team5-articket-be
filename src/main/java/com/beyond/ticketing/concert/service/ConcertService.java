package com.beyond.ticketing.concert.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.beyond.ticketing.concert.domain.*;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.*;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.dtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class ConcertService {
    @Value("${aws.s3.bucket}")
    private String bucket;

    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;
    private final SeatMapRepository seatMapRepository;
    private final SeatRepository seatRepository;
    private final ConcertScheduleRepository scheduleRepository;
    private final S3Client s3Client;
    private final ConcertPolicyRepository concertPolicyRepository;
    private final SeatDefinitionRepository seatDefinitionRepository;
    private final ObjectMapper objectMapper;
    private final com.beyond.ticketing.payment.repository.OrderRepository orderRepository;

    @Autowired
    public ConcertService(ConcertRepository concertRepository, MemberRepository memberRepository, SeatMapRepository seatMapRepository, SeatRepository seatRepository, ConcertScheduleRepository scheduleRepository, S3Client s3Client, ConcertPolicyRepository concertPolicyRepository, SeatDefinitionRepository seatDefinitionRepository, ObjectMapper objectMapper, com.beyond.ticketing.payment.repository.OrderRepository orderRepository) {
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
        this.seatMapRepository = seatMapRepository;
        this.seatRepository = seatRepository;
        this.scheduleRepository = scheduleRepository;
        this.s3Client = s3Client;
        this.concertPolicyRepository = concertPolicyRepository;
        this.seatDefinitionRepository = seatDefinitionRepository;
        this.objectMapper = objectMapper;
        this.orderRepository = orderRepository;
    }

    /* ******************* COMMON ******************* */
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

                // category 필터 (정확일치)
                if (dto.getCategory() != null && !dto.getCategory().isBlank()) {
                    try {
                        ConcertCategory cat = ConcertCategory.valueOf(dto.getCategory().toUpperCase().trim());
                        predicates.add(cb.equal(root.get("category"), cat));
                    } catch (IllegalArgumentException e) {
                        log.warn("잘못된 카테고리 값: {}", dto.getCategory());
                    }
                }

                // status 필터 (정확일치) - status가 enum이면 타입 맞춰 변환 필요
                if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
                    predicates.add(cb.equal(root.get("status"), dto.getStatus().trim()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Concert> concertPage = concertRepository.findAll(specification, pageable);

        return concertPage.map(concert -> {
            ConcertListDto listDto = ConcertListDto.fromEntity(concert);

            // 공연장명
            if (concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null) {
                listDto.setVenueName(concert.getSeatMap().getVenue().getName());
            }

            // 회차 정보 (회차 수, 시작일, 종료일)
            List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(concert.getId());
            if (schedules != null && !schedules.isEmpty()) {
                listDto.setScheduleCount(schedules.size());

                LocalDateTime minDate = schedules.stream()
                        .map(ConcertSchedule::getPlayTime)
                        .min(LocalDateTime::compareTo)
                        .orElse(null);
                LocalDateTime maxDate = schedules.stream()
                        .map(ConcertSchedule::getPlayTime)
                        .max(LocalDateTime::compareTo)
                        .orElse(null);

                listDto.setScheduleStartDate(minDate);
                listDto.setScheduleEndDate(maxDate);
            } else {
                listDto.setScheduleCount(0);
            }

            return listDto;
        });
    }

    // 공연 상세조회
    @Transactional(readOnly = true)
    public ConcertOrganizerDetailDto getDetail(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다: " + concertId));

        boolean isPublished = concert.getStatus() == ConcertStatus.PUBLISHED;

        if (principal == null) {
            // 게스트(비로그인): PUBLISHED 공연만 조회 가능
            if (!isPublished) {
                throw new EntityNotFoundException("공연 조회 권한이 없거나 아직 게시되지 않은 공연입니다.");
            }
        } else {
            // 로그인 사용자: ADMIN / 주최자 본인은 모든 상태 조회 가능, 그 외는 PUBLISHED만
            Member member = memberRepository.findByEmail(principal)
                    .orElseThrow(() -> new EntityNotFoundException("회원 정보가 없습니다."));

            boolean isAdmin = member.getRole() == Role.ADMIN;
            boolean isOwner = concert.getMember().getEmail().equals(principal);

            if (!isAdmin && !isOwner && !isPublished) {
                throw new EntityNotFoundException("공연 조회 권한이 없거나 아직 게시되지 않은 공연입니다.");
            }
        }

        SeatMap seatMap = seatMapRepository.findById(concert.getSeatMap().getId())
                .orElseThrow(() -> new EntityNotFoundException("좌석맵을 찾을 수 없습니다."));

        return ConcertOrganizerDetailDto.from(concert, seatMap);
    }

    // concertId에 따른 회차 조회
    @Transactional(readOnly = true)
    public Page<ConcertScheduleResponseDto> getSchedulesByConcertId(Long concertId, Pageable pageable) {
        concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));

        return scheduleRepository.findByConcertIdWithFetch(concertId, pageable)
                .map(this::toResponseDto);
    }

    /* ******************* ORGANIZER ******************* */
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

        Concert concert = dto.toEntity(member, seatMap);
        Concert savedConcert = concertRepository.save(concert);

        // 썸네일 업로드
        if (dto.getThumImg() != null && !dto.getThumImg().isEmpty()) {
            String thumbUrl = uploadS3ImageForConcert(savedConcert.getId(), dto.getThumImg(), "thumb");
            savedConcert.updateThumImgUrl(thumbUrl);
            concertRepository.save(savedConcert);
        }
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

        // 신규 썸네일 업로드 처리
        if (dto.getNewThumImg() != null && !dto.getNewThumImg().isEmpty()) {
            String thumbUrl = uploadS3ImageForConcert(concertId, dto.getNewThumImg(), "thumb");
            dto.setThumImgUrl(thumbUrl);
        }

        Concert updatedConcert = dto.toEntity(concert, seatMap);
        concertRepository.save(updatedConcert);
    }

    // 내 공연 목록 조회
    @Transactional(readOnly = true)
    public Page<ConcertOrganizerListDto> getMyConcerts(String principal, Pageable pageable) {

        Member member = memberRepository.findByEmail(principal)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));

        return concertRepository.findByMember(member, pageable)
                .map(ConcertOrganizerListDto::from);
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
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 공연입니다."));

        // 2. 공연 정책 등록 여부 검증 (기본 가격 정책(BASE_PRICE)이 있는지 검증)
        ConcertPolicy pricePolicy = concertPolicyRepository.findByConcertIdAndType(concertId, PolicyType.BASE_PRICE)
                .orElseThrow(() -> new IllegalStateException("해당 공연의 기본 가격 정책이 등록되지 않았습니다. " +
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

    // 여러 날짜 일괄 회차 생성
    public List<ConcertScheduleResponseDto> createBulkSchedules(Long concertId, BulkScheduleCreateDto dto) {
        // 1. 공연 및 가격 정책 확인
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 공연입니다."));

        ConcertPolicy pricePolicy = concertPolicyRepository.findByConcertIdAndType(concertId, PolicyType.BASE_PRICE)
                .orElseThrow(() -> new IllegalStateException("가격 정책을 먼저 등록해주세요."));

        Long seatMapId = concert.getSeatMap().getId();

        // 단계 A: 모든 날짜 중복 검증 (하나라도 실패하면 전체 롤백)
        for (LocalDateTime playTime : dto.getPlayTimes()) {
            validateScheduleOverlap(seatMapId, playTime, null);
        }

        // 가격 정책 파싱 및 좌석 정의 로딩
        Map<String, Long> priceMap;
        try {
            priceMap = objectMapper.readValue(pricePolicy.getConfig(), new TypeReference<Map<String, Long>>() {});
        } catch (Exception e) {
            throw new IllegalArgumentException("가격 정책 형식이 올바르지 않습니다.");
        }
        List<SeatDefinition> definitions = seatDefinitionRepository.findBySeatMapId(seatMapId);

        // 단계 B: 검증 통과 후 스케줄 일괄 생성
        ConcertScheduleStatus initialStatus = dto.getStatus() != null ? dto.getStatus() : ConcertScheduleStatus.DRAFT;

        List<ConcertSchedule> schedules = dto.getPlayTimes().stream()
                .map(playTime -> ConcertSchedule.builder()
                        .concert(concert)
                        .playTime(playTime)
                        .bookingStart(dto.getBookingStart())
                        .bookingEnd(dto.getBookingEnd())
                        .status(initialStatus)
                        .build())
                .collect(Collectors.toList());

        List<ConcertSchedule> savedSchedules = scheduleRepository.saveAll(schedules);

        // 저장된 각 스케줄에 좌석 생성 (ID가 확정된 이후에 실행)
        for (ConcertSchedule saved : savedSchedules) {
            createSeats(saved, definitions, priceMap);
        }

        log.info("일괄 회차 생성 완료: concertId={}, 생성 수={}", concertId, savedSchedules.size());

        return savedSchedules.stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    // 회차 수정 - 중복 검증 추가 및 완성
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

    // 회차 삭제
    public void deleteSchedule(Long scheduleId) {
        ConcertSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new EntityNotFoundException("회차를 찾을 수 없습니다: " + scheduleId));

        // 판매된 좌석이 있는지 확인 (판매된 좌석이 있으면 삭제 불가)
        boolean hasSoldSeats = seatRepository.existsByScheduleIdAndSeatStatus(scheduleId, SeatStatus.SOLD);
        if (hasSoldSeats) {
            throw new IllegalStateException("이미 판매된 좌석이 있는 회차는 삭제할 수 없습니다.");
        }

        // S3 이미지 삭제
        if (schedule.getConcertDetailImgUrls() != null) {
            for (String detailUrl : schedule.getConcertDetailImgUrls()) {
                String detailFileName = schedule.extractFileNameFromUrl(detailUrl);
                if (detailFileName != null) {
                    s3Client.deleteObject(builder -> builder.bucket(bucket).key(detailFileName));
                }
            }
        }

        scheduleRepository.delete(schedule);
    }

    // 회차별 통계
    @Transactional(readOnly = true)
    public ConcertStatsDto getScheduleStats(Long scheduleId) {
        ConcertSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new EntityNotFoundException("회차 없음"));

        Long totalSeats = seatRepository.countByScheduleId(scheduleId);
        Long soldSeats = seatRepository.countByScheduleIdAndSeatStatus(scheduleId, SeatStatus.SOLD);
        Long heldSeats = seatRepository.countByScheduleIdAndSeatStatus(scheduleId, SeatStatus.HELD);
        Long availableSeats = seatRepository.countByScheduleIdAndSeatStatus(scheduleId, SeatStatus.AVAILABLE);

        // 점유율 계산 (판매된 좌석 기준)
        Double occupancyRate = totalSeats > 0 ? (double) soldSeats / totalSeats * 100 : 0.0;

        return ConcertStatsDto.builder()
                .concertId(schedule.getConcert().getId())
                .title(schedule.getConcert().getTitle() + " - " + schedule.getPlayTime())
                .totalSeats(totalSeats)
                .availableSeats(availableSeats)
                .reservedSeats(heldSeats) // DTO의 reservedSeats 필드를 선점(HELD) 데이터로 활용
                .soldSeats(soldSeats)
                .occupancyRate(occupancyRate)
                .build();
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
        return toPolicyResDto(policy);
    }

    // concertId에 따른 정책 조회
    @Transactional(readOnly = true)
    public List<ConcertPolicyResDto> getPoliciesByConcertId(Long concertId) {
        concertRepository.findById(concertId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));

        List<ConcertPolicy> policies = concertPolicyRepository.findByConcertId(concertId);
        return policies.stream()
                .map(this::toPolicyResDto)
                .collect(Collectors.toList());
    }

    // 회차별 등급별 가격 조회
    @Transactional(readOnly = true)
    public List<ScheduleGradePriceDto> getSchedulePrices(Long scheduleId) {
        scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new EntityNotFoundException("회차 없음"));

        List<Object[]> results = seatRepository.findGradePricesByScheduleId(scheduleId);
        return results.stream()
                .map(res -> ScheduleGradePriceDto.builder()
                        .gradeName((String) res[0])
                        .price((Long) res[1])
                        .build())
                .collect(Collectors.toList());
    }

    // 공연별 주문 목록 조회
    @Transactional(readOnly = true)
    public Page<OrderDto> getConcertOrders(Long concertId, Pageable pageable) {
        return orderRepository.findByConcertId(concertId, pageable)
                .map(this::toOrderDto);
    }

    // 주문 상세 조회 (매니저용)
    @Transactional(readOnly = true)
    public OrderDto getOrderDetails(Long orderId) {
        Ordering order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("주문 없음"));
        return toOrderDto(order);
    }

    // 가격/정책 이력 조회 (현재는 현재 정책 리스트 반환으로 대체)
    @Transactional(readOnly = true)
    public List<ConcertPolicyResDto> getPolicyHistory(Long concertId) {
        return getPoliciesByConcertId(concertId);
    }

    private OrderDto toOrderDto(Ordering order) {
        List<OrderSeatDetailDto> seatDetails = order.getOrderList().stream()
                .map(od -> {
                    Seat seat = od.getSeat();
                    String seatDefName = seat.getSeatDefinition().getSeatSection().getName() +
                            seat.getSeatDefinition().getRowNo() +
                            seat.getSeatDefinition().getSeatNo();
                    return OrderSeatDetailDto.builder()
                            .id(seat.getId())
                            .price(seat.getPrice())
                            .seatDefName(seatDefName)
                            .version(seat.getVersion())
                            .build();
                })
                .collect(Collectors.toList());

        return OrderDto.builder()
                .scheduleDate(order.getScheduleDate())
                .concertName(order.getConcertName())
                .amount(order.getAmount())
                .seatDetails(seatDetails)
                .status(order.getStatus())
                .venueName(order.getVenueName())
                .concertUrl(order.getConcertUrl())
                .build();
    }

    // 정책 수정
    public ConcertPolicyResDto updatePolicy(Long policyId, ConcertPolicyCreateDto dto) {
        ConcertPolicy policy = concertPolicyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("정책을 찾을 수 없습니다: " + policyId));

        policy.update(dto.getConfig());
        // Note: type은 일반적으로 수정하지 않음. 필요시 logic 추가 가능.

        return toPolicyResDto(policy);
    }

    // 정책 삭제
    public void deletePolicy(Long policyId) {
        ConcertPolicy policy = concertPolicyRepository.findById(policyId)
                .orElseThrow(() -> new EntityNotFoundException("정책을 찾을 수 없습니다: " + policyId));
        concertPolicyRepository.delete(policy);
    }

    /* ******************* PRIVATE UTILS ******************* */
    private ConcertPolicyResDto toPolicyResDto(ConcertPolicy policy) {
        return ConcertPolicyResDto.builder()
                .id(policy.getId())
                .type(policy.getType())
                .config(policy.getConfig())
                .concertId(policy.getConcert().getId())
                .build();
    }

    // S3 이미지 업로드 메서드들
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

    private String uploadS3ImageForConcert(Long concertId, MultipartFile image, String imageType) {
        String fileName = String.format("concert-%d-%s-%s-%s",
                concertId, imageType, UUID.randomUUID(), image.getOriginalFilename());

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

    // S3 커스텀 파일명 이미지 업로드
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

    // 스케줄 응답 DTO 변환
    private ConcertScheduleResponseDto toResponseDto(ConcertSchedule schedule) {
        return ConcertScheduleResponseDto.builder()
                .id(schedule.getId())
                .playTime(schedule.getPlayTime())
                .bookingStart(schedule.getBookingStart())
                .bookingEnd(schedule.getBookingEnd())
                .status(schedule.getStatus())
                .concertDetailImgUrls(schedule.getConcertDetailImgUrls() != null ?
                        schedule.getConcertDetailImgUrls() : new ArrayList<>())
                .build();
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
}
