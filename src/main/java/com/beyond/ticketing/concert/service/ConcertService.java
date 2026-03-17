package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.concert.domain.*;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.*;
import com.beyond.ticketing.payment.repository.PaymentRepository;
import com.beyond.ticketing.payment.repository.PaymentTransactionRepository;
import com.beyond.ticketing.seat.domain.*;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.payment.dtos.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import com.beyond.ticketing.concert.dtos.OrganizerGradeSalesDto;
import com.beyond.ticketing.concert.dtos.OrganizerSectionSalesDto;
import com.beyond.ticketing.concert.dtos.OrganizerSeatInsightOverviewDto;
import com.beyond.ticketing.concert.dtos.OrganizerSettlementReportDto;
import com.beyond.ticketing.concert.dtos.OrganizerSettlementRowDto;
import com.beyond.ticketing.concert.dtos.OrganizerScheduleOptionDto;
import org.springframework.security.access.AccessDeniedException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;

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
    private final SseAlarmService sseAlarmService;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentRepository paymentRepository;
    private final ConcertPolicyResolverService concertPolicyResolverService;

    @Autowired
    public ConcertService(ConcertRepository concertRepository, MemberRepository memberRepository, SeatMapRepository seatMapRepository, SeatRepository seatRepository, ConcertScheduleRepository scheduleRepository, S3Client s3Client, ConcertPolicyRepository concertPolicyRepository, SeatDefinitionRepository seatDefinitionRepository, ObjectMapper objectMapper, com.beyond.ticketing.payment.repository.OrderRepository orderRepository, SseAlarmService sseAlarmService, PaymentTransactionRepository paymentTransactionRepository, PaymentRepository paymentRepository, ConcertPolicyResolverService concertPolicyResolverService) {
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
        this.sseAlarmService = sseAlarmService;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.paymentRepository = paymentRepository;
        this.concertPolicyResolverService = concertPolicyResolverService;
    }

    /* ******************* COMMON ******************* */
    @Transactional(readOnly = true)
    public ConcertRankingResDto getRanking(String periodStr, String baseDateStr, String categoryStr, Pageable pageable) {
        RankingPeriod period;
        try {
            period = RankingPeriod.valueOf(periodStr.toUpperCase());
        } catch (Exception e) {
            period = RankingPeriod.DAY;
        }

        LocalDateTime baseDate;
        if (baseDateStr == null || baseDateStr.isBlank()) {
            baseDate = LocalDateTime.now();
        } else {
            try {
                baseDate = LocalDate.parse(baseDateStr).atStartOfDay();
            } catch (DateTimeParseException e) {
                baseDate = LocalDateTime.now();
            }
        }

        LocalDateTime start;
        LocalDateTime end = baseDate.with(LocalTime.MAX);

        switch (period) {
            case DAY:
                start = baseDate.with(LocalTime.MIN);
                break;
            case WEEK:
                start = baseDate.minusDays(6).with(LocalTime.MIN);
                break;
            case MONTH:
                start = baseDate.minusDays(29).with(LocalTime.MIN);
                break;
            default:
                start = baseDate.with(LocalTime.MIN);
        }

        ConcertCategory category = null;
        if (categoryStr != null && !categoryStr.isBlank()) {
            try {
                category = ConcertCategory.valueOf(categoryStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Invalid category input for ranking: {}", categoryStr);
            }
        }

        Page<Object[]> rankingData = concertRepository.findRanking(start, end, category, pageable);
        Long totalBookings = concertRepository.getTotalBookingCount(start, end, category);
        if (totalBookings == null) totalBookings = 0L;

        final long finalTotalBookings = totalBookings;
        List<ConcertRankingItemDto> items = new ArrayList<>();
        int rank = (int) pageable.getOffset() + 1;

        for (Object[] row : rankingData.getContent()) {
            Concert concert = (Concert) row[0];
            Long count = (Long) row[1];

            items.add(ConcertRankingItemDto.builder()
                    .rank(rank++)
                    .concertId(concert.getId())
                    .title(concert.getTitle())
                    .category(concert.getCategory() != null ? concert.getCategory().name() : null)
                    .venueName(concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null ? concert.getSeatMap().getVenue().getName() : null)
                    .scheduleStartDate(concert.getScheduleStartDate())
                    .scheduleEndDate(concert.getScheduleEndDate())
                    .posterUrl(concert.getThumImgUrl())
                    .bookingCount(count)
                    .bookingRate(finalTotalBookings > 0 ? (double) count / finalTotalBookings * 100 : 0.0)
                    .build());
        }

        return ConcertRankingResDto.builder()
                .baseDate(baseDate.toLocalDate().toString())
                .period(period.name())
                .items(items)
                .build();
    }

    @Transactional(readOnly = true)
    public Page<ConcertUpcomingResDto> getUpcomingConcerts(String categoryStr, List<String> regions, Pageable pageable) {
        Specification<Concert> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. 기본 상태 필터 (UPCOMING 또는 AVAILABLE 이면서 ticketingOpenAt이 미래인 것)
            // 프론트 요청에 따라 '오픈 예정'인 것만 조회. 보통 status가 UPCOMING이면 ticketingOpenAt이 미래임.
            predicates.add(cb.equal(root.get("status"), ConcertStatus.UPCOMING));

            // 2. ticketingOpenAt 범위 (오늘 ~ 1년 이내)
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime oneYearLater = now.plusYears(1);
            predicates.add(cb.greaterThanOrEqualTo(root.get("ticketingOpenAt"), now));
            predicates.add(cb.lessThanOrEqualTo(root.get("ticketingOpenAt"), oneYearLater));

            // 3. 카테고리 필터
            if (categoryStr != null && !categoryStr.isBlank()) {
                try {
                    ConcertCategory category = ConcertCategory.valueOf(categoryStr.toUpperCase().trim());
                    predicates.add(cb.equal(root.get("category"), category));
                } catch (IllegalArgumentException e) {
                    log.warn("Invalid category input for upcoming concerts: {}", categoryStr);
                }
            }

            // 4. 지역 필터
            if (regions != null && !regions.isEmpty()) {
                List<Predicate> regionPredicates = new ArrayList<>();
                Join<Object, Object> seatMapJoin = root.join("seatMap", JoinType.LEFT);
                Join<Object, Object> venueJoin = seatMapJoin.join("venue", JoinType.LEFT);
                Join<Object, Object> addressJoin = venueJoin.join("venueAddress", JoinType.LEFT);

                for (String region : regions) {
                    if (region == null || region.isBlank()) continue;
                    regionPredicates.add(cb.like(venueJoin.get("name"), "%" + region.trim() + "%"));
                    regionPredicates.add(cb.like(addressJoin.get("formattedAddress"), "%" + region.trim() + "%"));
                }
                if (!regionPredicates.isEmpty()) {
                    predicates.add(cb.or(regionPredicates.toArray(new Predicate[0])));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return concertRepository.findAll(spec, pageable)
                .map(ConcertUpcomingResDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<ConcertListDto> findAll(Pageable pageable, ConcertListDto dto) {
        Specification<Concert> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 기본적으로 DRAFT와 HIDDEN이 아닌 공연만 노출 (사용자용)
            predicates.add(cb.notEqual(root.get("status"), ConcertStatus.DRAFT));
            predicates.add(cb.notEqual(root.get("status"), ConcertStatus.HIDDEN));

            if (dto != null) {
                // 키워드 검색 (제목)
                if (dto.getKeyword() != null && !dto.getKeyword().isBlank()) {
                    predicates.add(cb.like(root.get("title"), "%" + dto.getKeyword().trim() + "%"));
                }

                // 단일 카테고리 필터링 (category 파라미터)
                if (dto.getCategory() != null && !dto.getCategory().isBlank()) {
                    try {
                        predicates.add(cb.equal(root.get("category"), ConcertCategory.valueOf(dto.getCategory().toUpperCase().trim())));
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid category input for findAll: {}", dto.getCategory());
                    }
                }

                // 다중 카테고리 필터링 (기존 지원 유지)
                if (dto.getCategories() != null && !dto.getCategories().isEmpty()) {
                    List<ConcertCategory> catList = dto.getCategories().stream()
                            .map(c -> {
                                try {
                                    return ConcertCategory.valueOf(c.toUpperCase().trim());
                                } catch (IllegalArgumentException e) {
                                    log.warn("Invalid category in list: {}", c);
                                    return null;
                                }
                            })
                            .filter(java.util.Objects::nonNull)
                            .collect(Collectors.toList());
                    if (!catList.isEmpty()) predicates.add(root.get("category").in(catList));
                }

                // status 필터 처리 (ConcertStatus 기준)
                if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
                    try {
                        predicates.add(cb.equal(root.get("status"), ConcertStatus.valueOf(dto.getStatus().toUpperCase().trim())));
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid status input for findAll: {}", dto.getStatus());
                    }
                }

                if (dto.getRegions() != null && !dto.getRegions().isEmpty()) {
                    List<Predicate> regionPredicates = new ArrayList<>();
                    Join<Object, Object> seatMapJoin = root.join("seatMap", JoinType.LEFT);
                    Join<Object, Object> venueJoin = seatMapJoin.join("venue", JoinType.LEFT);
                    Join<Object, Object> addressJoin = venueJoin.join("venueAddress", JoinType.LEFT);

                    for (String region : dto.getRegions()) {
                        regionPredicates.add(cb.like(venueJoin.get("name"), "%" + region + "%"));
                        regionPredicates.add(cb.like(addressJoin.get("formattedAddress"), "%" + region + "%"));
                    }
                    predicates.add(cb.or(regionPredicates.toArray(new Predicate[0])));
                }

                // 기간 필터링
                if (dto.getFilterStartDate() != null || dto.getFilterEndDate() != null) {
                    LocalDateTime fStart = dto.getFilterStartDate() != null ? dto.getFilterStartDate() : LocalDateTime.of(1900, 1, 1, 0, 0);
                    LocalDateTime fEnd = dto.getFilterEndDate() != null ? dto.getFilterEndDate() : LocalDateTime.of(2100, 12, 31, 23, 59);

                    predicates.add(cb.and(
                            cb.greaterThanOrEqualTo(root.get("scheduleStartDate"), fStart),
                            cb.lessThanOrEqualTo(root.get("scheduleEndDate"), fEnd)
                    ));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Concert> concertPage = concertRepository.findAll(spec, pageable);
        return concertPage.map(ConcertListDto::fromEntity);
    }

    // 공연 상세조회
    @Transactional(readOnly = true)
    public ConcertDetailDto getDetail(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId).orElseThrow(() -> new EntityNotFoundException("공연 없음"));
        if (principal == null && (concert.getStatus() == ConcertStatus.DRAFT ||
                        concert.getStatus() == ConcertStatus.HIDDEN))
            throw new EntityNotFoundException("조회 권한 없음");

        List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(concertId);
        LocalDateTime startDate = schedules.stream().map(ConcertSchedule::getPlayTime).min(LocalDateTime::compareTo).orElse(null);
        LocalDateTime endDate = schedules.stream().map(ConcertSchedule::getPlayTime).max(LocalDateTime::compareTo).orElse(null);

        String priceRange = "";
        List<ConcertPolicy> policies = concertPolicyRepository.findByConcertId(concertId);
        ConcertPolicy basePricePolicy = policies.stream()
                .filter(p -> p.getType() == PolicyType.BASE_PRICE)
                .findFirst().orElse(null);

        if (basePricePolicy != null) {
            try {
                Map<String, Long> prices = objectMapper.readValue(basePricePolicy.getConfig(), new TypeReference<Map<String, Long>>() {
                });
                if (!prices.isEmpty()) {
                    long min = prices.values().stream().mapToLong(v -> v).min().orElse(0);
                    long max = prices.values().stream().mapToLong(v -> v).max().orElse(0);
                    if (min == max) priceRange = String.format("%,d원", min);
                    else priceRange = String.format("%,d원 ~ %,d원", min, max);
                }
            } catch (Exception e) {
                log.warn("Failed to parse price policy for concertId {}: {}", concertId, e.getMessage());
            }
        }

        ConcertDetailDto.VenueDto venueDto = null;
        if (concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null) {
            Venue venue = concert.getSeatMap().getVenue();
            venueDto = ConcertDetailDto.VenueDto.builder()
                    .id(venue.getId())
                    .name(venue.getName())
                    .address(venue.getVenueAddress() != null ? venue.getVenueAddress().getFormattedAddress() : "")
                    .latitude(venue.getVenueAddress() != null ? venue.getVenueAddress().getLatitude() : null)
                    .longitude(venue.getVenueAddress() != null ? venue.getVenueAddress().getLongitude() : null)
                    .build();
        }

        return ConcertDetailDto.builder()
                .id(concert.getId())
                .title(concert.getTitle())
                .description("") // TODO: 엔티티에 필드 추가 필요 시 반영
                .category(concert.getCategory() != null ? concert.getCategory().name() : "콘서트")
                .status(concert.getStatus() != null ? concert.getStatus().name() : "DRAFT")
                .seatMapId(concert.getSeatMap() != null ? concert.getSeatMap().getId() : null)
                .thumImgUrl(concert.getThumImgUrl())
                .detailImgUrls(new ArrayList<>(concert.getDetailImgUrls()))
                .venue(venueDto)
                .priceRange(priceRange)
                .ticketingOpenAt(concert.getTicketingOpenAt())
                .scheduleStartDate(startDate)
                .scheduleEndDate(endDate)
                .durationMinutes(0) // TODO: 엔티티에 필드 추가 필요 시 반영
                .ageLimit(concert.getAgeLimit())
                .bookingCount(concert.getBookingCount())
                .likeCount(concert.getLikeCount())
                .reviewCount(concert.getReviewCount())
                .performanceTimeInfo("") // TODO: 엔티티에 필드 추가 필요 시 반영
                .videoUrl("") // TODO: 엔티티에 필드 추가 필요 시 반영
                .build();
    }

    // concertId에 따른 회차 조회
    @Transactional(readOnly = true)
    public Page<ConcertScheduleResponseDto> getSchedulesByConcertId(Long id, Pageable p) {
        return scheduleRepository.findByConcertIdWithFetch(id, p).map(this::toResponseDto);
    }

    /* ******************* ORGANIZER ******************* */
    // 공연 등록
    public void save(String email, ConcertOrganizerCreateDto dto) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));
        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId()).orElseThrow(() -> new EntityNotFoundException("배치도 없음"));
        Concert concert = concertRepository.save(dto.toEntity(member, seatMap));
        if (dto.getThumImg() != null && !dto.getThumImg().isEmpty()) {
            concert.updateThumImgUrl(uploadS3ImageForConcert(concert.getId(), dto.getThumImg(), "thumb"));
        }
        if (dto.getDetailImgs() != null && !dto.getDetailImgs().isEmpty()) {
            concert.updateDetailImgUrls(uploadS3ImagesForConcert(concert.getId(), dto.getDetailImgs(), "detail"));
        }
        concertRepository.save(concert);
    }

    // 공연 수정
    public void update(String principal, Long id, ConcertOrganizerUpdateDto dto) {
        Concert concert = concertRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연 없음"));
        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId()).orElseThrow(() -> new EntityNotFoundException("배치도 없음"));

        // 썸네일 업데이트
        if (dto.getNewThumImg() != null && !dto.getNewThumImg().isEmpty()) {
            dto.setThumImgUrl(uploadS3ImageForConcert(id, dto.getNewThumImg(), "thumb"));
        } else {
            dto.setThumImgUrl(concert.getThumImgUrl());
        }

        // 상세 이미지 업데이트 (기존 유지할 URL 리스트 + 신규 업로드 파일)
        List<String> finalDetailUrls = new ArrayList<>();
        if (dto.getDetailImgUrls() != null) {
            finalDetailUrls.addAll(dto.getDetailImgUrls());
        }
        if (dto.getNewDetailImgs() != null && !dto.getNewDetailImgs().isEmpty()) {
            finalDetailUrls.addAll(uploadS3ImagesForConcert(id, dto.getNewDetailImgs(), "detail"));
        }

        // 이미지 개수 제한 (최대 10장)
        if (finalDetailUrls.size() > 10) {
            throw new IllegalArgumentException("상세 이미지는 최대 10장까지 등록 가능합니다.");
        }
        dto.setDetailImgUrls(finalDetailUrls);

        concertRepository.save(dto.toEntity(concert, seatMap));

        // 예매자들에게 공연 정보 변경 알림 발송
        try {
            List<Ordering> orders = orderRepository.findByConcertId(id);
            Set<Long> memberIds = orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PAID)
                    .map(o -> o.getMember().getId())
                    .collect(Collectors.toSet());

            for (Long memberId : memberIds) {
                sseAlarmService.sendConcertNotification(
                        memberId,
                        "CONCERT_UPDATED",
                        String.format("예매하신 공연 '%s'의 상세 정보가 변경되었습니다. 내용을 확인해 주세요.", concert.getTitle()),
                        "/concerts/" + id
                );
            }
        } catch (Exception e) {
            log.error("Failed to send concert update SSE notification", e);
        }
    }

    // 내 공연 목록 조회
    @Transactional(readOnly = true)
    public Page<ConcertOrganizerListDto> getMyConcerts(String p, String keyword, Pageable pageable) {
        Member member = memberRepository.findByEmailAndDelYn(p, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));
        return concertRepository.findByMemberAndTitleContaining(member, keyword, pageable)
                .map(ConcertOrganizerListDto::from);
    }

    // 공연 숨기기
    public void hideConcert(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new RuntimeException("권한이 없습니다.");
        }

        // HIDDEN은 스케줄러가 덮어쓰지 않도록 별도 상태로 관리
        concert.hide();
    }

    // 공연 숨김 해제 (보이기)
    public void showConcert(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연이 없습니다."));

        if (!concert.getMember().getEmail().equals(principal)) {
            throw new RuntimeException("권한이 없습니다.");
        }

        List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(concertId);

        // 회차가 하나도 없으면 다시 작성중 공연으로 복원
        if (schedules.isEmpty()) {
            concert.unhide(ConcertStatus.DRAFT);
            return;
        }

        // 숨김 해제 시 회차 상태를 기준으로 복원
        boolean hasOpenSchedule = schedules.stream()
                .anyMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.OPEN);

        boolean hasReadySchedule = schedules.stream()
                .anyMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.READY);

        boolean allClosed = schedules.stream()
                .allMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.CLOSED);

        if (hasOpenSchedule) {
            // 하나라도 예매 중 회차가 있으면 공연도 예매 가능
            concert.unhide(ConcertStatus.AVAILABLE);
        } else if (hasReadySchedule) {
            // 예매 중은 없고 오픈 예정 회차가 있으면 공연은 오픈 예정
            concert.unhide(ConcertStatus.UPCOMING);
        } else if (allClosed) {
            // 모든 회차가 마감된 경우에만 공연 마감 처리
            concert.unhide(ConcertStatus.CLOSED);
        } else {
            // 회차가 있어도 아직 전부 DRAFT인 경우는 다시 초안 상태
            concert.unhide(ConcertStatus.DRAFT);
        }
    }

    // 공연 판매 요약
    @Transactional(readOnly = true)
    public ConcertStatsDto getStats(String p, Long id) {
        Concert c = concertRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연 없음"));
        if (!c.getMember().getEmail().equals(p)) throw new AccessDeniedException("권한 없음");

        Long totalSeats = seatRepository.countAllSeatsByConcertIdAndOrganizer(p, id);
        Long soldSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(p, id, SeatStatus.SOLD);
        Long reservedSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(p, id, SeatStatus.HELD);
        Long availableSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(p, id, SeatStatus.AVAILABLE);

        long total = totalSeats != null ? totalSeats : 0L;
        long sold = soldSeats != null ? soldSeats : 0L;
        long reserved = reservedSeats != null ? reservedSeats : 0L;
        long available = availableSeats != null ? availableSeats : 0L;

        double occupancyRate = total > 0 ? (sold * 100.0 / total) : 0.0;

        return ConcertStatsDto.builder()
                .concertId(id)
                .title(c.getTitle())
                .totalSeats(total)
                .soldSeats(sold)
                .reservedSeats(reserved)
                .availableSeats(available)
                .occupancyRate(occupancyRate)
                .seatsGenerated(total > 0)
                .build();
    }

    // 주최자 대시보드 요약: KPI 카드 + TOP3 + 최근 7일 매출 그래프 데이터
    // 공연 목록 정렬 파라미터를 안전하게 정리하는 메서드
    private Pageable sanitizeConcertPageable(Pageable pageable) {
        Set<String> allowedSortProperties = new HashSet<>();
        allowedSortProperties.add("id");
        allowedSortProperties.add("title");
        allowedSortProperties.add("category");
        allowedSortProperties.add("status");
        allowedSortProperties.add("ageLimit");

        List<Sort.Order> safeOrders = new ArrayList<>();
        for (Sort.Order order : pageable.getSort()) {
            if (allowedSortProperties.contains(order.getProperty())) {
                safeOrders.add(order);
            }
        }

        Sort safeSort = safeOrders.isEmpty()
                ? Sort.by(Sort.Order.desc("id"))
                : Sort.by(safeOrders);

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), safeSort);
    }

    @Transactional(readOnly = true)
    public OrganizerDashboardOverviewDto getDashboardOverview(String principal) {
        LocalDate today = LocalDate.now();
        LocalDateTime startOfToday = today.atStartOfDay();
        LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();
        LocalDateTime startOfMonth = YearMonth.from(today).atDay(1).atStartOfDay();

        Long todaySales = paymentTransactionRepository.sumNetSalesByOrganizerAndCreatedBetween(principal, startOfToday, startOfTomorrow);
        Long thisMonthSales = paymentTransactionRepository.sumNetSalesByOrganizerAndCreatedBetween(principal, startOfMonth, startOfTomorrow);
        Long totalSales = paymentTransactionRepository.sumNetSalesByOrganizer(principal);

        Long todayOrderCount = orderRepository.countByOrganizerAndStatusAndCreatedBetween(principal, OrderStatus.PAID, startOfToday, startOfTomorrow);
        List<Object[]> topRows = paymentTransactionRepository.findTopScheduleNetSalesByOrganizer(principal, PageRequest.of(0, 3));

        List<OrganizerTopConcertDto> topConcerts = topRows.stream()
                .map(row -> {
                    Long scheduleId = ((Number) row[0]).longValue();
                    Long concertId = ((Number) row[1]).longValue();
                    String title = (String) row[2];
                    ConcertStatus status = (ConcertStatus) row[3];
                    LocalDateTime playTime = (LocalDateTime) row[4];
                    ConcertScheduleStatus scheduleStatus = (ConcertScheduleStatus) row[5];
                    long revenue = ((Number) row[6]).longValue();

                    Long totalSeats = seatRepository.countByScheduleId(scheduleId);
                    Long remainingSeats = seatRepository.countByScheduleIdAndSeatStatus(scheduleId, SeatStatus.AVAILABLE);

                    long totalSeatCount = totalSeats != null ? totalSeats : 0L;
                    long remainingSeatCount = remainingSeats != null ? remainingSeats : 0L;
                    long soldSeats = totalSeatCount - remainingSeatCount;
                    double bookingRate = totalSeatCount > 0 ? (soldSeats * 100.0 / totalSeatCount) : 0.0;

//                    String titleWithSchedule = playTime != null
//                            ? title + " (" + playTime.format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")) + ")"
//                            : title;

                    Concert concert = concertRepository.findById(concertId)
                            .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

                    return OrganizerTopConcertDto.builder()
                            .scheduleId(scheduleId)
                            .concertId(concertId)
                            .title(title)
                            .playTime(playTime)
                            .status(status)
                            .scheduleStatus(scheduleStatus)
                            .revenue(revenue)
                            .remainingSeats(remainingSeatCount)
                            .totalSeats(totalSeatCount)
                            .bookingRate(bookingRate)
                            .thumImgUrl(concert.getThumImgUrl())
                            .venueName(
                                    concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null
                                            ? concert.getSeatMap().getVenue().getName()
                                            : null
                            )
                            .ageLimit(concert.getAgeLimit())
                            .build();
                })
                .collect(Collectors.toList());

        List<OrganizerConcertAlertDto> upcomingConcerts = scheduleRepository
                .findUpcomingConcertAlertsByOrganizer(principal, PageRequest.of(0, 5))
                .stream()
                .map(row -> {
                    Long concertId = ((Number) row[0]).longValue();
                    String concertTitle = (String) row[1];
                    LocalDateTime nextPlayTime = (LocalDateTime) row[2];
                    Long scheduleCount = ((Number) row[3]).longValue();

                    Long totalSeats = seatRepository.countAllSeatsByConcertIdAndOrganizer(principal, concertId);
                    Long remainingSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(
                            principal,
                            concertId,
                            SeatStatus.AVAILABLE
                    );

                    long totalSeatCount = totalSeats != null ? totalSeats : 0L;
                    long remainingSeatCount = remainingSeats != null ? remainingSeats : 0L;
                    long soldSeatCount = totalSeatCount - remainingSeatCount;
                    double bookingRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                    Concert concert = concertRepository.findById(concertId)
                            .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

                    return OrganizerConcertAlertDto.builder()
                            .concertId(concertId)
                            .concertTitle(concertTitle)
                            .nextPlayTime(nextPlayTime)
                            .scheduleCount(scheduleCount)
                            .totalSeats(totalSeatCount)
                            .remainingSeats(remainingSeatCount)
                            .bookingRate(bookingRate)
                            .thumImgUrl(concert.getThumImgUrl())
                            .ageLimit(concert.getAgeLimit())
                            .build();
                })
                .toList();

        List<OrganizerConcertAlertDto> closingSoonConcerts = scheduleRepository
                .findClosingSoonConcertAlertsByOrganizer(principal, PageRequest.of(0, 5))
                .stream()
                .map(row -> {
                    Long concertId = ((Number) row[0]).longValue();
                    String concertTitle = (String) row[1];
                    LocalDateTime nextPlayTime = (LocalDateTime) row[2];
                    Long scheduleCount = ((Number) row[3]).longValue();

                    Long totalSeats = seatRepository.countAllSeatsByConcertIdAndOrganizer(principal, concertId);
                    Long remainingSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(
                            principal,
                            concertId,
                            SeatStatus.AVAILABLE
                    );

                    long totalSeatCount = totalSeats != null ? totalSeats : 0L;
                    long remainingSeatCount = remainingSeats != null ? remainingSeats : 0L;
                    long soldSeatCount = totalSeatCount - remainingSeatCount;
                    double bookingRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                    Concert concert = concertRepository.findById(concertId)
                            .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

                    return OrganizerConcertAlertDto.builder()
                            .concertId(concertId)
                            .concertTitle(concertTitle)
                            .nextPlayTime(nextPlayTime)
                            .scheduleCount(scheduleCount)
                            .totalSeats(totalSeatCount)
                            .remainingSeats(remainingSeatCount)
                            .bookingRate(bookingRate)
                            .thumImgUrl(concert.getThumImgUrl())
                            .ageLimit(concert.getAgeLimit())
                            .build();
                })
                .toList();

        LocalDate fromDate = today.minusDays(6);
        LocalDateTime fromDateTime = fromDate.atStartOfDay();

        Map<LocalDate, Long> dailySalesMap = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            dailySalesMap.put(fromDate.plusDays(i), 0L);
        }

        // 쿼리에 없는 날짜는 0으로 유지해서 FE 차트 포맷을 고정
        for (Object[] row : paymentTransactionRepository.findDailyNetSalesByOrganizer(principal, fromDateTime, startOfTomorrow)) {
            LocalDate date = toLocalDate(row[0]);
            Long amount = ((Number) row[1]).longValue();
            dailySalesMap.put(date, amount);
        }

        List<OrganizerDailySalesDto> dailySales = dailySalesMap.entrySet().stream()
                .map(e -> OrganizerDailySalesDto.builder()
                        .date(e.getKey())
                        .salesAmount(e.getValue())
                        .build())
                .collect(Collectors.toList());

        return OrganizerDashboardOverviewDto.builder()
                .todaySalesAmount(todaySales != null ? todaySales : 0L)
                .thisMonthSalesAmount(thisMonthSales != null ? thisMonthSales : 0L)
                .totalSalesAmount(totalSales != null ? totalSales : 0L)
                .todayOrderCount(todayOrderCount != null ? todayOrderCount : 0L)
                .topConcerts(topConcerts)
                .dailySalesLast7Days(dailySales)
                .upcomingConcerts(upcomingConcerts)
                .closingSoonConcerts(closingSoonConcerts)
                .build();
    }

    /**
     * 주최자 좌석 인사이트 화면에 필요한 좌석 판매 현황을 집계
     * 현재 기준:
     * 구역별 판매 동향
     * 등급별 판매율
     * 전체 잔여석 현황
     *
     *  우선순위:
     *  1. scheduleId가 있으면 해당 회차 기준
     *  2. concertId만 있으면 해당 공연 전체 회차 기준
     *  3. 둘 다 없으면 주최자 전체 공연 기준
     */
    @Transactional(readOnly = true)
    public OrganizerSeatInsightOverviewDto getSeatInsightOverview(String principal, Long concertId, Long scheduleId) {
        List<OrganizerSectionSalesDto> sectionSales;
        List<OrganizerGradeSalesDto> gradeSales;
        Long totalSeats;
        Long soldSeats;
        Long remainingSeats;

        if (scheduleId != null) {
            sectionSales = seatRepository.findSectionSalesSummaryByScheduleIdAndOrganizer(principal, scheduleId)
                    .stream()
                    .map(row -> {
                        String sectionName = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerSectionSalesDto.builder()
                                .sectionName(sectionName)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            gradeSales = seatRepository.findGradeSalesSummaryByScheduleIdAndOrganizer(principal, scheduleId)
                    .stream()
                    .map(row -> {
                        String grade = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerGradeSalesDto.builder()
                                .grade(grade)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            totalSeats = seatRepository.countAllSeatsByScheduleIdAndOrganizer(principal, scheduleId);
            soldSeats = seatRepository.countSeatsByScheduleIdAndOrganizerAndStatus(principal, scheduleId, SeatStatus.SOLD);
            remainingSeats = seatRepository.countSeatsByScheduleIdAndOrganizerAndStatus(principal, scheduleId, SeatStatus.AVAILABLE);

        } else if (concertId != null) {
            sectionSales = seatRepository.findSectionSalesSummaryByConcertIdAndOrganizer(principal, concertId)
                    .stream()
                    .map(row -> {
                        String sectionName = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerSectionSalesDto.builder()
                                .sectionName(sectionName)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            gradeSales = seatRepository.findGradeSalesSummaryByConcertIdAndOrganizer(principal, concertId)
                    .stream()
                    .map(row -> {
                        String grade = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerGradeSalesDto.builder()
                                .grade(grade)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            totalSeats = seatRepository.countAllSeatsByConcertIdAndOrganizer(principal, concertId);
            soldSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(principal, concertId, SeatStatus.SOLD);
            remainingSeats = seatRepository.countSeatsByConcertIdAndOrganizerAndStatus(principal, concertId, SeatStatus.AVAILABLE);

        } else {
            sectionSales = seatRepository.findSectionSalesSummaryByOrganizer(principal)
                    .stream()
                    .map(row -> {
                        String sectionName = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerSectionSalesDto.builder()
                                .sectionName(sectionName)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            gradeSales = seatRepository.findGradeSalesSummaryByOrganizer(principal)
                    .stream()
                    .map(row -> {
                        String grade = (String) row[0];
                        long totalSeatCount = ((Number) row[1]).longValue();
                        long soldSeatCount = ((Number) row[2]).longValue();
                        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

                        return OrganizerGradeSalesDto.builder()
                                .grade(grade)
                                .totalSeats(totalSeatCount)
                                .soldSeats(soldSeatCount)
                                .remainingSeats(totalSeatCount - soldSeatCount)
                                .soldRate(soldRate)
                                .build();
                    })
                    .toList();

            totalSeats = seatRepository.countAllSeatsByOrganizer(principal);
            soldSeats = seatRepository.countSeatsByOrganizerAndStatus(principal, SeatStatus.SOLD);
            remainingSeats = seatRepository.countSeatsByOrganizerAndStatus(principal, SeatStatus.AVAILABLE);
        }

        long totalSeatCount = totalSeats != null ? totalSeats : 0L;
        long soldSeatCount = soldSeats != null ? soldSeats : 0L;
        long remainingSeatCount = remainingSeats != null ? remainingSeats : 0L;
        double soldRate = totalSeatCount > 0 ? (soldSeatCount * 100.0 / totalSeatCount) : 0.0;

        return OrganizerSeatInsightOverviewDto.builder()
                .sectionSales(sectionSales)
                .gradeSales(gradeSales)
                .totalSeats(totalSeatCount)
                .soldSeats(soldSeatCount)
                .remainingSeats(remainingSeatCount)
                .soldRate(soldRate)
                .build();
    }

    /**
     * 주최자 좌석 인사이트 화면에서 사용할 공연/회차 선택 옵션을 조회
     * 프론트의 공연 셀렉트, 회차 셀렉트에 표시할 목록을 내려줌
     */
    @Transactional(readOnly = true)
    public List<OrganizerScheduleOptionDto> getSeatInsightScheduleOptions(String principal) {
        return scheduleRepository.findScheduleOptionsByOrganizer(principal)
                .stream()
                .map(row -> {
                    Long scheduleId = ((Number) row[0]).longValue();
                    Long concertId = ((Number) row[1]).longValue();
                    String concertTitle = (String) row[2];
                    String scheduleLabel = String.valueOf(row[3]);

                    return OrganizerScheduleOptionDto.builder()
                            .scheduleId(scheduleId)
                            .concertId(concertId)
                            .concertTitle(concertTitle)
                            .scheduleLabel(scheduleLabel)
                            .build();
                })
                .toList();
    }

    /**
     * 주최자 정산/리포트 화면용 월별 정산 내역을 조회
     * 현재 기준:
     * - 월별 순매출 = 월별 PaymentTransaction.amount 합계
     * - 정산 금액은 우선 순매출과 동일하게 사용
     * - 현재 월은 집계 중, 이전 월은 정산 완료로 표시
     */
    @Transactional(readOnly = true)
    public OrganizerSettlementReportDto getSettlementReport(String principal) {
        return getSettlementReport(principal, 14, null, null);
    }

    @Transactional(readOnly = true)
    public OrganizerSettlementReportDto getSettlementReport(String principal, int days) {
        return getSettlementReport(principal, days, null, null);
    }

    @Transactional(readOnly = true)
    public OrganizerSettlementReportDto getSettlementReport(String principal, int days, Long concertId, Long scheduleId) {
        String currentMonth = YearMonth.now().toString();
        // 프론트에서 과도한 범위를 요청해도 차트 길이가 깨지지 않도록 제한
        int safeDays = Math.max(7, Math.min(days, 90));
        LocalDate today = LocalDate.now();
        LocalDate fromDate = today.minusDays(safeDays - 1L);
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime startOfTomorrow = today.plusDays(1).atStartOfDay();
        LocalDateTime startOfMonth = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime startOfNextMonth = startOfMonth.plusMonths(1);

        // 쿼리 결과가 없는 날짜도 0으로 채워 차트 x축을 고정
        Map<LocalDate, OrganizerDailyRevenueRefundDto> dailyTrendMap = new LinkedHashMap<>();
        for (int i = 0; i < safeDays; i++) {
            LocalDate date = fromDate.plusDays(i);
            dailyTrendMap.put(date, OrganizerDailyRevenueRefundDto.builder()
                    .date(date)
                    .salesAmount(0L)
                    .refundAmount(0L)
                    .netAmount(0L)
                    .build());
        }

        // 선택한 공연/회차 범위 기준으로 일별 매출/환불 추이를 집계
        for (Object[] row : paymentTransactionRepository.findDailySalesRefundSummaryByScope(
                principal,
                fromDateTime,
                startOfTomorrow,
                concertId,
                scheduleId
        )) {
            LocalDate date = toLocalDate(row[0]);
            long salesAmount = ((Number) row[1]).longValue();
            long refundAmount = ((Number) row[2]).longValue();

            dailyTrendMap.put(date, OrganizerDailyRevenueRefundDto.builder()
                    .date(date)
                    .salesAmount(salesAmount)
                    .refundAmount(refundAmount)
                    .netAmount(salesAmount - refundAmount)
                    .build());
        }

        // 요약 카드는 이번 달 수치와 누적 수치를 함께 내려줌
        Object[] thisMonthRefundSummaryRow = normalizeAggregateRow(paymentTransactionRepository.findRefundSummaryByScopeAndCreatedBetween(
                principal,
                startOfMonth,
                startOfNextMonth,
                concertId,
                scheduleId
        ));
        Object[] totalRefundSummaryRow = normalizeAggregateRow(paymentTransactionRepository.findRefundSummaryByScope(
                principal,
                concertId,
                scheduleId
        ));

        long thisMonthRefundAmount = ((Number) thisMonthRefundSummaryRow[0]).longValue();
        long thisMonthRefundCount = ((Number) thisMonthRefundSummaryRow[1]).longValue();
        long thisMonthSalesAmount = ((Number) thisMonthRefundSummaryRow[2]).longValue();
        long totalRefundAmount = ((Number) totalRefundSummaryRow[0]).longValue();
        long totalRefundCount = ((Number) totalRefundSummaryRow[1]).longValue();
        long totalSalesAmount = ((Number) totalRefundSummaryRow[2]).longValue();
        double thisMonthRefundRate = thisMonthSalesAmount > 0
                ? (thisMonthRefundAmount * 100.0) / thisMonthSalesAmount
                : 0.0;

        // 월별 정산 테이블도 동일한 필터 범위를 따름
        List<OrganizerSettlementRowDto> rows = paymentTransactionRepository.findMonthlyNetSalesByScope(principal, concertId, scheduleId)
                .stream()
                .map(row -> {
                    String settlementMonth = (String) row[0];
                    long totalRevenue = ((Number) row[1]).longValue();

                    String payoutStatus = settlementMonth.equals(currentMonth) ? "집계 중" : "정산 완료";
                    long settlementAmount = settlementMonth.equals(currentMonth) ? 0L : totalRevenue;

                    return OrganizerSettlementRowDto.builder()
                            .settlementMonth(settlementMonth)
                            .totalRevenue(totalRevenue)
                            .settlementAmount(settlementAmount)
                            .payoutStatus(payoutStatus)
                            .build();
                })
                .sorted(Comparator.comparing(OrganizerSettlementRowDto::getSettlementMonth).reversed())
                .collect(Collectors.toList());

        return OrganizerSettlementReportDto.builder()
                .refundSummary(OrganizerRefundSummaryDto.builder()
                        .thisMonthRefundAmount(thisMonthRefundAmount)
                        .totalRefundAmount(totalRefundAmount)
                        .thisMonthRefundCount(thisMonthRefundCount)
                        .totalRefundCount(totalRefundCount)
                        .thisMonthSalesAmount(thisMonthSalesAmount)
                        .totalSalesAmount(totalSalesAmount)
                        .thisMonthRefundRate(thisMonthRefundRate)
                        .build())
                .dailyRevenueRefunds(new ArrayList<>(dailyTrendMap.values()))
                .monthlySettlements(rows)
                .build();
    }

    // DB/JPA 구현체별 날짜 타입 차이를 흡수하기 위한 변환 유틸
    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        throw new IllegalArgumentException("Unsupported date type: " + value);
    }

    /**
     * 입력받은 데이터(row)가 어떤 형태이든 간에,
     * 서비스 로직에서 즉시 사용할 수 있는 "평면적인(Flat) 1차원 배열"로 만들어 주는 역할
     * (JPA 구현체에 따라 단일 집계 결과가 한 번 더 감싸져 오는 경우를 흡수)
     * JPA에서 List<Object[]> 형태의 결과를 기대하고 쿼리를 실행할 때,
     * 특정 환경이나 복잡한 JOIN이 포함된 집계 쿼리에서는 결과가 다음과 같이 반환되는 경우 있음.
     * 기대값: [10000, 5, 50000] (순서대로 환불액, 환불수, 매출액)
     * 실제 반환값: [[10000, 5, 50000]] (1차원 배열 안에 다시 배열이 들어있음)
     * 이때 row[0]을 바로 숫자로 변환하려고 하면 ClassCastException이 발생
     * normalizeAggregateRow는 이를 감지하여 알맹이(nestedRow)만 쏙 빼내 줌
     */
    private Object[] normalizeAggregateRow(Object[] row) {
        // 상황 1: 결과가 아예 없는 경우
        if (row == null) {
            return new Object[]{0L, 0L, 0L};
        }
        // 상황 2: 결과가 2중 배열로 감싸져 있는 경우 (핵심)
        if (row.length == 1 && row[0] instanceof Object[] nestedRow) {
            return nestedRow;
        }
        // 상황 3: 정상적으로 1차원 배열인 경우
        return row;
    }

    // concertId에 따른 회차 생성
    public ConcertScheduleResponseDto createSchedule(Long id, ConcertScheduleRequestDto dto) {
        Concert concert = concertRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 공연입니다."));

        // BASE_PRICE, PURCHASE_LIMIT 두 정책이 모두 있어야 진행 가능
        validateRequiredPolicies(id);

        /**
         * DB 저장 전에 메모리 상에서 시간 비교만 수행
         * 잘못된 회차는 save, 좌석 생성, 이미지 업로드까지 가지 않게 미리 차단
         */
        validateScheduleWindow(dto.getPlayTime(), dto.getBookingStart(), dto.getBookingEnd());
        ConcertScheduleStatus initialStatus = validateCreatableScheduleStatus(dto.getStatus(), dto.getBookingStart());

        Long venueId = concert.getSeatMap().getVenue().getId();
        validateScheduleOverlap(venueId, dto.getPlayTime(), null);

        ConcertSchedule s = scheduleRepository.save(
                ConcertSchedule.builder()
                        .concert(concert)
                        .playTime(dto.getPlayTime())
                        .bookingStart(dto.getBookingStart())
                        .bookingEnd(dto.getBookingEnd())
                        .status(initialStatus)
                        .build()
        );

        ConcertPolicy policy = concertPolicyRepository.findByConcertIdAndType(id, PolicyType.BASE_PRICE)
                .orElseThrow(() -> new IllegalStateException("가격 정책 없음"));

        Map<String, Long> pm;
        try {
            pm = objectMapper.readValue(policy.getConfig(), new TypeReference<Map<String, Long>>() {});
        } catch (Exception e) {
            throw new RuntimeException("가격 정책 데이터 파싱 실패: " + e.getMessage());
        }

        createSeats(s, seatDefinitionRepository.findBySeatMapId(concert.getSeatMap().getId()), pm);

        // 회차 생성 후 공연 상태를 최신 회차 기준으로 동기화
        syncConcertStatusFromSchedules(concert);

        return toResponseDto(s);
    }

    // 여러 날짜 일괄 회차 생성
    public List<ConcertScheduleResponseDto> createBulkSchedules(Long id, BulkScheduleCreateDto dto) {
        Concert concert = concertRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 공연입니다."));

        Long venueId = concert.getSeatMap().getVenue().getId();

        // BASE_PRICE, PURCHASE_LIMIT 두 정책이 모두 있어야 진행 가능
        validateRequiredPolicies(id);

        // 회차 시간 순서 검증
        for (LocalDateTime pt : dto.getPlayTimes()) {
            validateScheduleWindow(pt, dto.getBookingStart(), dto.getBookingEnd());
        }
        ConcertScheduleStatus initialStatus = validateCreatableScheduleStatus(dto.getStatus(), dto.getBookingStart());

        // 일괄 회차 생성시 같은 날짜 중복 검사
        validateDuplicateDatesInRequest(dto.getPlayTimes());

        List<ConcertSchedule> schedulesToSave = dto.getPlayTimes().stream()
                .map(pt -> {
                    validateScheduleOverlap(venueId, pt, null);

                    return ConcertSchedule.builder()
                            .concert(concert)
                            .playTime(pt)
                            .bookingStart(dto.getBookingStart())
                            .bookingEnd(dto.getBookingEnd())
                            .status(initialStatus)
                            .build();
                })
                .collect(Collectors.toList());

        List<ConcertSchedule> saved = scheduleRepository.saveAll(schedulesToSave);

        ConcertPolicy policy = concertPolicyRepository.findByConcertIdAndType(id, PolicyType.BASE_PRICE)
                .orElseThrow(() -> new IllegalStateException("기본 가격 정책(BASE_PRICE)을 찾을 수 없습니다."));

        Map<String, Long> pm;
        try {
            pm = objectMapper.readValue(policy.getConfig(), new TypeReference<Map<String, Long>>() {});
        } catch (Exception e) {
            throw new RuntimeException("가격 정책 데이터 파싱 실패: " + e.getMessage());
        }

        /**
         * seatDefinition은 회차마다 다시 조회하지 않고 한 번만 조회해서 재사용
         */
        List<SeatDefinition> defs = seatDefinitionRepository.findBySeatMapId(concert.getSeatMap().getId());
        for (ConcertSchedule s : saved) {
            createSeats(s, defs, pm);
        }

        // 여러 회차 생성 후 한 번만 동기화
        syncConcertStatusFromSchedules(concert);

        return saved.stream().map(this::toResponseDto).collect(Collectors.toList());
    }

    /**
     * 회차 시간 순서 검증
     * - 예매 오픈 시각 < 예매 마감 시각
     * - 예매 마감 시각 < 공연 시작 시각
     */
    private void validateScheduleWindow(LocalDateTime playTime,
                                        LocalDateTime bookingStart,
                                        LocalDateTime bookingEnd) {
        if (playTime == null) {
            throw new IllegalArgumentException("공연 시작 시간이 비어 있습니다.");
        }
        if (bookingStart == null) {
            throw new IllegalArgumentException("예매 오픈 시각이 비어 있습니다.");
        }
        if (bookingEnd == null) {
            throw new IllegalArgumentException("예매 마감 시각이 비어 있습니다.");
        }
        if (!bookingStart.isBefore(bookingEnd)) {
            throw new IllegalArgumentException("예매 오픈 시각은 예매 마감 시각보다 빨라야 합니다.");
        }
        if (!bookingEnd.isBefore(playTime)) {
            throw new IllegalArgumentException("예매 마감 시각은 공연 시작 시간보다 빨라야 합니다.");
        }
    }

    // 회차 생성시 상태(DRAFT, READY) 체크
    private ConcertScheduleStatus validateCreatableScheduleStatus(ConcertScheduleStatus requestedStatus, LocalDateTime bookingStart) {
        ConcertScheduleStatus status = requestedStatus != null ? requestedStatus : ConcertScheduleStatus.DRAFT;

        if (status != ConcertScheduleStatus.DRAFT && status != ConcertScheduleStatus.READY) {
            throw new IllegalArgumentException("회차 생성 시에는 노출 대기 또는 오픈 예정만 선택할 수 있습니다.");
        }
        LocalDateTime boundary = LocalDateTime.now().plusDays(30);

        if (bookingStart.isAfter(boundary) && status != ConcertScheduleStatus.DRAFT) {
            throw new IllegalArgumentException("예매 오픈이 30일보다 많이 남은 회차는 노출 대기로만 생성할 수 있습니다.");
        }

        if (!bookingStart.isAfter(boundary) && status != ConcertScheduleStatus.READY) {
            throw new IllegalArgumentException("예매 오픈이 30일 이내인 회차는 오픈 예정으로만 생성할 수 있습니다.");
        }

        return status;
    }



    // 회차 수정 - 중복 검증 추가 및 완성
    public ConcertScheduleResponseDto updateSchedule(Long id, ConcertScheduleUpdateRequestDto dto) {
        ConcertSchedule s = scheduleRepository.findById(id).orElseThrow();

        validateScheduleWindow(dto.getPlayTime(), dto.getBookingStart(), dto.getBookingEnd());

        // 같은 공연의 회차가 2개 이상이면 예매 오픈/마감 시간은 개별 수정 불가
        List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(s.getConcert().getId());
        if (schedules.size() > 1) {
            boolean bookingWindowChanged =
                    !s.getBookingStart().equals(dto.getBookingStart()) ||
                            !s.getBookingEnd().equals(dto.getBookingEnd());

            if (bookingWindowChanged) {
                throw new IllegalArgumentException("회차가 2개 이상인 공연은 예매 오픈/마감 시간을 개별 수정할 수 없습니다.");
            }
        }

        Long venueId = s.getConcert().getSeatMap().getVenue().getId();
        validateScheduleOverlap(venueId, dto.getPlayTime(), id);

        s.updateSchedule(dto.getPlayTime(), dto.getBookingStart(), dto.getBookingEnd(), dto.getStatus());

        // 회차 수정 후 공연 상태 재계산
        syncConcertStatusFromSchedules(s.getConcert());

        // 예매자들에게 회차 정보 변경 알림 발송
        try {
            List<Ordering> orders = orderRepository.findByScheduleId(id);
            Set<Long> memberIds = orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PAID)
                    .map(o -> o.getMember().getId())
                    .collect(Collectors.toSet());

            for (Long memberId : memberIds) {
                sseAlarmService.sendConcertNotification(
                        memberId,
                        "SCHEDULE_UPDATED",
                        String.format("예매하신 공연 '%s'의 회차 정보(일시 등)가 변경되었습니다.", s.getConcert().getTitle()),
                        "/mypage/orders" // 주문 목록으로 이동
                );
            }
        } catch (Exception e) {
            log.error("Failed to send schedule update SSE notification", e);
        }

        return toResponseDto(s);
    }

    // 회차 삭제
    public void deleteSchedule(Long id) {
        if (seatRepository.existsByScheduleIdAndSeatStatus(id, SeatStatus.SOLD))
            throw new RuntimeException("이미 판매된 좌석이 있어 삭제할 수 없습니다.");

        ConcertSchedule s = scheduleRepository.findById(id).orElse(null);
        if (s == null) return;

        // 회차 삭제는 노출 대기(DRAFT), 오픈 예정(READY) 상태만 허용
        if (s.getStatus() != ConcertScheduleStatus.DRAFT &&
                s.getStatus() != ConcertScheduleStatus.READY) {
            throw new IllegalArgumentException("회차 삭제는 노출 대기 또는 오픈 예정 상태에서만 가능합니다.");
        }

        Concert concert = s.getConcert();

        // 삭제 전 예매자 정보 수집
        List<Long> memberIds = new ArrayList<>();
        try {
            List<Ordering> orders = orderRepository.findByScheduleId(id);
            memberIds = orders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PAID)
                    .map(o -> o.getMember().getId())
                    .distinct()
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to collect member ids for schedule deletion notification", e);
        }

        String concertTitle = s.getConcert().getTitle();

        // FK 걸린 좌석을 먼저 삭제
        List<Seat> seats = seatRepository.findByScheduleId(id);
        if (!seats.isEmpty()) {
            seatRepository.deleteAll(seats);
        }

        // 회차 삭제
        scheduleRepository.deleteById(id);

        // 삭제 후 남은 회차 기준으로 공연 상태 동기화
         syncConcertStatusFromSchedules(concert);

        // 예매자들에게 회차 취소 알림 발송
        for (Long memberId : memberIds) {
            try {
                sseAlarmService.sendConcertNotification(
                        memberId,
                        "SCHEDULE_CANCELED",
                        String.format("예매하신 공연 '%s'의 특정 회차가 취소되었습니다. 환불 절차를 확인해 주세요.", concertTitle),
                        "/mypage/orders"
                );
            } catch (Exception e) {
                log.error("Failed to send schedule cancellation SSE", e);
            }
        }
    }

    // 회차별 통계
    @Transactional(readOnly = true)
    public ConcertStatsDto getScheduleStats(Long id) {
        ConcertSchedule s = scheduleRepository.findById(id).orElseThrow();
        long total = seatRepository.countByScheduleId(id);
        long sold = seatRepository.countByScheduleIdAndSeatStatus(id, SeatStatus.SOLD);
        return ConcertStatsDto.builder().concertId(s.getConcert().getId()).title(s.getConcert().getTitle()).totalSeats(total).soldSeats(sold).occupancyRate(total > 0 ? (double) sold / total * 100 : 0).build();
    }

    // concertId에 따른 정책 추가
    public ConcertPolicyResDto createPolicy(Long id, ConcertPolicyCreateDto dto) {
        Concert concert = concertRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연이 없습니다."));

        validatePolicyEditable(concert, dto.getType());

        // 정책 타입은 공연당 1개만 허용
        if (concertPolicyRepository.existsByConcertIdAndType(id, dto.getType())) {
            throw new IllegalArgumentException("해당 정책은 이미 등록되어 있습니다.");
        }

        ConcertPolicy saved = concertPolicyRepository.save(
                ConcertPolicy.builder()
                        .type(dto.getType())
                        .config(dto.getConfig())
                        .concert(concert)
                        .build()
        );

        /**
         * PURCHASE_LIMIT는 좌석 선점/주문 생성에서 캐시될 수 있으므로
         * 등록 직후 캐시를 무효화해 새 값 바로 반영
         */
        if (dto.getType() == PolicyType.PURCHASE_LIMIT) {
            concertPolicyResolverService.evictPurchaseLimitCache(id);
        }
        return toPolicyResDto(saved);
    }

    // concertId에 따른 정책 조회
    @Transactional(readOnly = true)
    public List<ConcertPolicyResDto> getPoliciesByConcertId(Long id) {
        return concertPolicyRepository.findByConcertId(id).stream().map(this::toPolicyResDto).collect(Collectors.toList());
    }

    // 회차별 등급별 가격 조회
    @Transactional(readOnly = true)
    public List<ScheduleGradePriceDto> getSchedulePrices(Long id) {
        return seatRepository.findGradePricesByScheduleId(id).stream().map(res -> ScheduleGradePriceDto.builder().gradeName((String) res[0]).price((Long) res[1]).build()).collect(Collectors.toList());
    }

    // 공연별 주문 목록 조회
    @Transactional(readOnly = true)
    public Page<OrderDto> getConcertOrders(Long id, Pageable p) {
        return orderRepository.findByConcertId(id, p).map(this::toOrderDto);
    }

    // 주문 상세 조회 (주최자용)
    @Transactional(readOnly = true)
    public Page<OrderDto> getOrganizerReportDetails(String principal, OrganizerReportSearchDto searchDto, Pageable pageable) {
        Specification<Ordering> spec = (root, query, cb) -> {
            query.distinct(true);

            Join<Ordering, com.beyond.ticketing.payment.domain.OrderDetail> orderDetailJoin = root.join("orderList", JoinType.INNER);
            Join<com.beyond.ticketing.payment.domain.OrderDetail, com.beyond.ticketing.seat.domain.Seat> seatJoin = orderDetailJoin.join("seat", JoinType.INNER);
            Join<com.beyond.ticketing.seat.domain.Seat, ConcertSchedule> scheduleJoin = seatJoin.join("schedule", JoinType.INNER);
            Join<ConcertSchedule, Concert> concertJoin = scheduleJoin.join("concert", JoinType.INNER);
            Join<Concert, Member> organizerJoin = concertJoin.join("member", JoinType.INNER);

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(organizerJoin.get("email"), principal));

            if (searchDto.getConcertId() != null) {
                predicates.add(cb.equal(concertJoin.get("id"), searchDto.getConcertId()));
            }
            if (searchDto.getScheduleId() != null) {
                predicates.add(cb.equal(scheduleJoin.get("id"), searchDto.getScheduleId()));
            }

            // DTO의 status(String)를 OrderStatus(Enum)으로 변환
            if (searchDto.getStatus() != null && !searchDto.getStatus().isBlank()) {
                try {
                    OrderStatus orderStatus = OrderStatus.valueOf(searchDto.getStatus().toUpperCase().trim());
                    predicates.add(cb.equal(root.get("status"), orderStatus));
                } catch (IllegalArgumentException e) {
                    // 잘못된 status 값이 들어오면 무시하거나, 혹은 예외를 발생시킬 수 있음
                    // 여기서는 무시하도록 처리
                }
            }

            if (searchDto.getKeyword() != null && !searchDto.getKeyword().isBlank()) {
                String trimmedKeyword = searchDto.getKeyword().trim();
                List<Predicate> keywordPredicates = new ArrayList<>();
                keywordPredicates.add(cb.like(cb.lower(concertJoin.get("title")), "%" + trimmedKeyword.toLowerCase() + "%"));

                if (trimmedKeyword.chars().allMatch(Character::isDigit)) {
                    keywordPredicates.add(cb.equal(root.get("id"), Long.parseLong(trimmedKeyword)));
                }

                predicates.add(cb.or(keywordPredicates.toArray(new Predicate[0])));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return orderRepository.findAll(spec, pageable).map(this::toOrderDtoForOrganizerReport);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderDetails(Long id) {
        return toOrderDto(orderRepository.findByIdWithDetail(id).orElseThrow());
    }

    // 가격/정책 이력 조회 (현재는 현재 정책 리스트 반환으로 대체)
    @Transactional(readOnly = true)
    public List<ConcertPolicyResDto> getPolicyHistory(Long id) {
        return getPoliciesByConcertId(id);
    }

    private OrderDto toOrderDto(Ordering o) {
        List<OrderSeatDetailDto> sd = o.getOrderList().stream()
                .map(od -> OrderSeatDetailDto.builder()
                        .id(od.getSeat().getId())
                        .price(od.getSeat().getPrice())
                        .seatDefName(
                                od.getSeat().getSeatDefinition().getSeatSection().getName()
                                        + od.getSeat().getSeatDefinition().getRowNo()
                                        + od.getSeat().getSeatDefinition().getSeatNo()
                        )
                        .version(od.getSeat().getVersion())
                        .build())
                .collect(Collectors.toList());

        return OrderDto.builder()
                .id(o.getId())
                .createdAt(o.getCreated_time() != null ? o.getCreated_time().toString() : null)
                .concertId(o.getConcertId())
                // 회차 ID
                // 주문 상세 → 좌석맵 보기 / 리포트 상세 → 좌석맵 보기 연결에 사용
                .scheduleId(o.getScheduleId())
                .scheduleDate(o.getScheduleDate())
                .concertName(o.getConcertName())
                .amount(o.getAmount())
                .seatDetails(sd)
                .status(o.getStatus())
                .venueName(o.getVenueName())
                .concertUrl(o.getConcertUrl())
                .build();
    }

    // 정책 수정
    public ConcertPolicyResDto updatePolicy(Long id, ConcertPolicyCreateDto dto) {
        ConcertPolicy policy = concertPolicyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연 정책이 없습니다."));

        Concert concert = policy.getConcert();

        // 가격 정책 / 구매 수량 제한 정책 수정 가능 여부 검증
        validatePolicyEditable(concert, policy.getType());

        policy.update(dto.getConfig());

        if (policy.getType() == PolicyType.PURCHASE_LIMIT) {
            concertPolicyResolverService.evictPurchaseLimitCache(concert.getId());
        }
        return toPolicyResDto(policy);
    }

    // 정책 삭제
    public void deletePolicy(Long id) {
        ConcertPolicy policy = concertPolicyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연 정책이 없습니다."));

        Concert concert = policy.getConcert();

        // 가격 정책 / 구매 수량 제한 정책 수정 가능 여부 검증
        validatePolicyEditable(concert, policy.getType());

        Long concertId = concert.getId();
        PolicyType type = policy.getType();

        concertPolicyRepository.delete(policy);

        if (type == PolicyType.PURCHASE_LIMIT) {
            concertPolicyResolverService.evictPurchaseLimitCache(concertId);
        }
    }

    private ConcertPolicyResDto toPolicyResDto(ConcertPolicy p) {
        return ConcertPolicyResDto.builder().id(p.getId()).type(p.getType()).config(p.getConfig()).concertId(p.getConcert().getId()).build();
    }

    // S3 이미지 업로드 메서드들
    private String uploadS3Image(Long id, MultipartFile img, String type) {
        String fn = "schedule-" + id + "-" + type + "-" + UUID.randomUUID();
        try {
            s3Client.putObject(PutObjectRequest.builder().bucket(bucket).key(fn).contentType(img.getContentType()).build(), RequestBody.fromBytes(img.getBytes()));
        } catch (IOException e) {
            throw new RuntimeException("이미지 업로드 중 오류가 발생했습니다. (Schedule ID: " + id + ")", e);
        }
        return s3Client.utilities().getUrl(b -> b.bucket(bucket).key(fn)).toExternalForm();
    }

    private String uploadS3ImageForConcert(Long id, MultipartFile img, String type) {
        String fn = "concert-" + id + "-" + type + "-" + UUID.randomUUID();
        try {
            s3Client.putObject(PutObjectRequest.builder().bucket(bucket).key(fn).contentType(img.getContentType()).build(), RequestBody.fromBytes(img.getBytes()));
        } catch (IOException e) {
            throw new RuntimeException("이미지 업로드 중 오류가 발생했습니다. (Concert ID: " + id + ")", e);
        }
        return s3Client.utilities().getUrl(b -> b.bucket(bucket).key(fn)).toExternalForm();
    }

    private List<String> uploadS3ImagesForConcert(Long id, List<MultipartFile> imgs, String type) {
        if (imgs == null || imgs.isEmpty()) return new ArrayList<>();
        return imgs.stream()
                .filter(img -> img != null && !img.isEmpty())
                .map(img -> uploadS3ImageForConcert(id, img, type))
                .collect(Collectors.toList());
    }

    // 스케줄 응답 DTO 변환
    private ConcertScheduleResponseDto toResponseDto(ConcertSchedule s) {
        List<Object[]> counts = seatRepository.countAvailableSeatsByGrade(s.getId());
        Map<String, Long> availabilityByGrade = counts.stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]
                ));
        long total = seatRepository.countByScheduleId(s.getId());
        long sold = seatRepository.countByScheduleIdAndSeatStatus(s.getId(), SeatStatus.SOLD);
        int rate = total > 0 ? (int) Math.round(sold * 100.0/ total) :0;
        return ConcertScheduleResponseDto.builder()
                .id(s.getId())
                .playTime(s.getPlayTime())
                .bookingStart(s.getBookingStart())
                .bookingEnd(s.getBookingEnd())
                .status(s.getStatus())
                .availabilityByGrade(availabilityByGrade)
                .totalSeats(total)
                .soldSeats(sold)
                .occupancyRate(rate)
                .build();
    }

    // 좌석(Seat) 일괄 생성 메서드
    private void createSeats(ConcertSchedule s, List<SeatDefinition> defs, Map<String, Long> pm) {
        seatRepository.saveAll(defs.stream().map(def -> Seat.builder().schedule(s).seatDefinition(def).seatStatus(SeatStatus.AVAILABLE).price(pm.get(def.getGradeDefault())).version(0L).build()).collect(Collectors.toList()));
    }

    // 스케줄 중복 확인 메서드
    private void validateScheduleOverlap(Long venueId, LocalDateTime playTime, Long excludeScheduleId) {
        LocalDateTime startOfDay = playTime.toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = playTime.toLocalDate().atTime(LocalTime.MAX);

        boolean exists = scheduleRepository.existsSchedulesByVenueAndDay(
                venueId,
                startOfDay,
                endOfDay,
                excludeScheduleId
        );

        if (exists) {
            String duplicatedDate = playTime.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
            throw new IllegalStateException("해당 공연장에는 이미 " + duplicatedDate + " 날짜의 공연 회차가 존재합니다.");
        }
    }

    // 주최자 좌석 인사이트 화면, 회차별 좌석 상태와 좌석맵 배치 정보를 구성해 반환
    @Transactional(readOnly = true)
    public OrganizerSeatMapInsightDto getOrganizerSeatMapInsights(String principal, OrganizerSeatMapSearchDto searchDto) {
        // 좌석맵 인사이트는 회차 기준으로만 의미가 있으므로 scheduleId 필수
        if (searchDto.getScheduleId() == null) {
            throw new IllegalArgumentException("scheduleId는 필수입니다.");
        }

        // 회차 좌석 전체 조회
        // seatDefinition, section, schedule, concert, seatMap 정보를 함께 써야 함
        List<Seat> seats = seatRepository.findByScheduleIdWithDetails(searchDto.getScheduleId());
        if (seats.isEmpty()) {
            throw new EntityNotFoundException("좌석 정보가 없습니다.");
        }

        ConcertSchedule schedule = seats.get(0).getSchedule();
        Concert concert = schedule.getConcert();
        SeatMap seatMap = concert.getSeatMap();

        // 첫 좌석을 기준으로 주최자 본인 공연인지 검증
        String organizerEmail = seats.get(0).getSchedule().getConcert().getMember().getEmail();
        if (!principal.equals(organizerEmail)) {
            throw new AccessDeniedException("해당 공연에 접근할 수 없습니다.");
        }

        // 취소 좌석 / 강조 좌석 저장용 집합
        Set<Long> canceledSeatIds = new HashSet<>();
        Set<Long> highlightSeatIds = new HashSet<>();

        // 해당 회차의 주문 목록 전체 조회
        List<Ordering> orders = orderRepository.findByScheduleId(searchDto.getScheduleId());

        for (Ordering order : orders) {
            for (OrderDetail od : order.getOrderList()) {
                Long seatId = od.getSeat().getId();

                // - REFUNDED = 부분 환불
                // - CANCELED = 전체 취소
                // 둘 다 좌석맵에서는 취소 좌석 색상으로 표기
                if (order.getStatus() == OrderStatus.CANCELED || order.getStatus() == OrderStatus.REFUNDED) {
                    canceledSeatIds.add(seatId);
                }

                // 특정 주문 강조 조회라면 해당 주문 좌석을 highlighted 처리
                if (searchDto.getOrderId() != null && order.getId().equals(searchDto.getOrderId())) {
                    highlightSeatIds.add(seatId);
                }
            }
        }

        // 좌석 내부 배치 간격
        // section 내부에서 row/seat 기준으로 상대 좌표 계산
        final double seatGap = 6.0;
        final double seatSize = 18.0;

        // 좌석맵용 좌석 DTO 변환
        List<OrganizerSeatMapSeatDto> seatDtos = seats.stream()
                .map(seat -> {
                    SeatDefinition def = seat.getSeatDefinition();
                    SeatSection section = def.getSeatSection();

                    // 좌석은 section 내부 상대 좌표만 계산
                    // 실제 회전/이동은 프론트에서 section 단위 그룹으로 처리
                    double relativeX = (def.getSeatNo() - 1) * (seatSize + seatGap);
                    double relativeY = (def.getRowNo() - 1) * (seatSize + seatGap);


                    /**
                     * 좌석 상태는 "현재 최종 상태"를 우선해서 판단
                     * 예:
                     * 과거에 취소된 적이 있어도 지금 다시 팔렸으면 SOLD
                     * 현재 AVAILABLE 이고 취소 이력이 있으면 CANCELED
                     */
                    String status = "AVAILABLE";

                    if (seat.getSeatStatus() == SeatStatus.SOLD) {
                        // 현재 실제 좌석 상태가 판매 완료면 최우선으로 SOLD 처리
                        status = "SOLD";
                    } else if (canceledSeatIds.contains(seat.getId())) {
                        // 현재는 비어 있지만 취소/환불 이력이 잡힌 좌석이면 CANCELED 처리
                        status = "CANCELED";
                    }


                    return OrganizerSeatMapSeatDto.builder()
                            .seatId(seat.getId())
                            .seatDefinitionId(def.getId())
                            .seatDefName(section.getName() + def.getRowNo() + "-" + def.getSeatNo())
                            .sectionName(section.getName())
                            .rowNo(def.getRowNo())
                            .seatNo(def.getSeatNo())

                            // section 그룹 위치
                            .sectionX(section.getXPos())
                            .sectionY(section.getYPos())
                            .sectionRotation(section.getRotation())

                            // section 내부 상대 좌표
                            .x(relativeX)
                            .y(relativeY)

                            .status(status)
                            .highlighted(highlightSeatIds.contains(seat.getId()))
                            .build();
                })
                .toList();

        long totalSeatCount = seatDtos.size();
        long soldSeatCount = seatDtos.stream().filter(s -> "SOLD".equals(s.getStatus())).count();
        long canceledSeatCount = seatDtos.stream().filter(s -> "CANCELED".equals(s.getStatus())).count();
        long availableSeatCount = totalSeatCount - soldSeatCount - canceledSeatCount;

        double occupancyRate = totalSeatCount == 0 ? 0.0 : (soldSeatCount * 100.0) / totalSeatCount;

        return OrganizerSeatMapInsightDto.builder()
                .concertId(concert.getId())
                .scheduleId(schedule.getId())
                .concertTitle(concert.getTitle())
                .scheduleLabel(schedule.getPlayTime().toString())

                // 요약 카드용
                .totalSeatCount(totalSeatCount)
                .soldSeatCount(soldSeatCount)
                .canceledSeatCount(canceledSeatCount)
                .availableSeatCount(availableSeatCount)
                .occupancyRate(occupancyRate)

                // 주문 강조용
                .highlightOrderId(searchDto.getOrderId())
                .highlightSeatIds(new ArrayList<>(highlightSeatIds))

                // 단일 stage 정보
                .stageX(seatMap != null ? seatMap.getStageX() : 0.0)
                .stageY(seatMap != null ? seatMap.getStageY() : 0.0)
                .stageWidth(seatMap != null ? seatMap.getStageWidth() : 300.0)
                .stageHeight(seatMap != null ? seatMap.getStageHeight() : 100.0)
                .stageRotation(seatMap != null ? seatMap.getStageRotation() : 0.0)

                // 다중 stage 정보
                .stageListJson(seatMap != null ? seatMap.getStageListJson() : null)

                .seats(seatDtos)
                .build();
    }
    /**
     * 리포트 목록 전용 DTO 변환
     * 성능 고려:
     * 목록에서 필요한 값만 계산
     * 취소/환불 시각은 payment -> transaction 로그에서 마지막 완료 이벤트 1개만 고름
     * 좌석 상세(seatDetails)는 이 화면에서 굳이 필요 없으면 null 또는 최소화 가능
     * 현재 다른 상세 화면과 DTO를 공유하므로 유지하되, 추후 전용 DTO 분리를 권장
     */
    private OrderDto toOrderDtoForOrganizerReport(Ordering o) {
        List<OrderSeatDetailDto> sd = o.getOrderList().stream()
                .map(od -> OrderSeatDetailDto.builder()
                        .id(od.getSeat().getId())
                        .price(od.getSeat().getPrice())
                        .seatDefName(
                                od.getSeat().getSeatDefinition().getSeatSection().getName()
                                        + od.getSeat().getSeatDefinition().getRowNo()
                                        + od.getSeat().getSeatDefinition().getSeatNo()
                        )
                        .version(od.getSeat().getVersion())
                        .build())
                .collect(Collectors.toList());

        String processedAt = resolveProcessedAt(o);

        return OrderDto.builder()
                .id(o.getId())
                .concertId(o.getConcertId())
                .scheduleId(o.getScheduleId())
                .memberId(o.getMember() != null ? o.getMember().getId() : null)
                .memberName(o.getMember() != null ? o.getMember().getName() : null)
                .amount(o.getAmount())
                .seatDetails(sd)
                .scheduleDate(o.getScheduleDate())
                .concertName(o.getConcertName())
                .venueName(o.getVenueName())
                .status(o.getStatus())
                .concertUrl(o.getConcertUrl())
                .createdAt(o.getCreated_time() != null ? o.getCreated_time().toString() : null)
                .processedAt(processedAt)
                .build();
    }

    /**
     * 취소/환불 처리 시각 계산.
     * 규칙:
     * PAID면 null
     * CANCELED / REFUNDED면 마지막 환불 완료 이벤트 시각
     * 성능 고려:
     * 목록 렌더링용이라 모든 거래 로그를 가공하지 않고
     * 필요한 타입만 필터링 후 max(created_time)만 구함.
     */
    private String resolveProcessedAt(Ordering order) {
        if (order.getStatus() != OrderStatus.CANCELED && order.getStatus() != OrderStatus.REFUNDED) {
            return null;
        }

        Payment payment = paymentRepository.findByOrder(order).orElse(null);
        if (payment == null) {
            return null;
        }

        Set<PaymentTransactionType> completedRefundTypes = EnumSet.of(
                PaymentTransactionType.PARTIAL_REFUNDED,
                PaymentTransactionType.REFUND_COMPLETED
        );

        Optional<LocalDateTime> latestProcessedAt = payment.getTransactions().stream()
                .filter(tx -> completedRefundTypes.contains(tx.getTransactionType()))
                .map(PaymentTransaction::getCreated_time)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder());

        return latestProcessedAt.map(LocalDateTime::toString).orElse(null);
    }

    /**
     * 가격 정책 / 구매 수량 제한 정책 수정 가능 여부 검증 위한 메서드
     *
     * 잠금 조건:
     * - 공연이 이미 게시되었거나
     * - 회차가 하나라도 생성된 경우
     */
    private void validatePolicyEditable(Concert concert, PolicyType type) {
        if (type != PolicyType.BASE_PRICE && type != PolicyType.PURCHASE_LIMIT) {
            return;
        }

        boolean isPublished = concert.getStatus() != ConcertStatus.DRAFT;
        boolean hasSchedules = scheduleRepository.existsByConcertId(concert.getId());

        if (isPublished || hasSchedules) {
            throw new IllegalStateException("이미 게시되었거나 회차가 생성된 공연은 가격 및 구매 수량 제한 정책을 수정할 수 없습니다.");
        }
    }

    /**
     * 회차 생성 전 필수 정책 존재 여부 검증
     * - BASE_PRICE: 좌석 생성 시 등급별 가격이 필요
     * - PURCHASE_LIMIT: 예매/선점 제한 정책
     */
    private void validateRequiredPolicies(Long concertId) {
        boolean hasBasePrice = concertPolicyRepository.existsByConcertIdAndType(concertId, PolicyType.BASE_PRICE);
        boolean hasPurchaseLimit = concertPolicyRepository.existsByConcertIdAndType(concertId, PolicyType.PURCHASE_LIMIT);

        if (!hasBasePrice && !hasPurchaseLimit) {
            throw new IllegalStateException("기본 가격(BASE_PRICE)과 구매 수량 제한(PURCHASE_LIMIT) 정책을 먼저 등록해 주세요.");
        }
        if (!hasBasePrice) {
            throw new IllegalStateException("기본 가격(BASE_PRICE) 정책을 먼저 등록해 주세요.");
        }
        if (!hasPurchaseLimit) {
            throw new IllegalStateException("구매 수량 제한(PURCHASE_LIMIT) 정책을 먼저 등록해 주세요.");
        }
    }

    /**
     * 일괄 회차 생성 요청 안에서 같은 날짜가 중복되는지 검사
     * 시간은 달라도 날짜가 같으면 동일 공연장 정책상 허용하지 않음
     */
    private void validateDuplicateDatesInRequest(List<LocalDateTime> playTimes) {
        Set<LocalDate> seenDates = new HashSet<>();
        Set<String> duplicatedDates = new java.util.LinkedHashSet<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd");

        for (LocalDateTime playTime : playTimes) {
            LocalDate date = playTime.toLocalDate();
            if (!seenDates.add(date)) {
                duplicatedDates.add(date.format(formatter));
            }
        }

        if (!duplicatedDates.isEmpty()) {
            throw new IllegalStateException(
                    "요청한 회차 목록에 같은 날짜가 중복되어 있습니다: " + String.join(", ", duplicatedDates)
            );
        }
    }
    /**
     * 현재 회차 상태를 기준으로 공연 상태를 동기화
     * 우선순위:
     * 1. OPEN 회차가 하나라도 있으면 공연은 AVAILABLE
     * 2. OPEN은 없고 READY 회차가 하나라도 있으면 공연은 UPCOMING
     * 3. 회차가 하나 이상 있고 전부 CLOSED이면 공연은 CLOSED
     * 4. 그 외(회차 없음, 전부 DRAFT, DRAFT/CLOSED 혼합 등)는 DRAFT
     *
     * 단, 공연이 HIDDEN 상태면 주최자가 사용자 화면에서 숨긴 상태이므로
     * 자동 상태 동기화를 수행하지 않음
     */
    private void syncConcertStatusFromSchedules(Concert concert) {
        // 사용자가 숨긴 공연은 스케줄러나 회차 변경으로 자동 복원되면 안 됨
        if (concert.getStatus() == ConcertStatus.HIDDEN) {
            return;
        }

        List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(concert.getId());

        // 회차가 없으면 아직 공개할 근거가 없으므로 초안 상태 유지
//        if (schedules.isEmpty()) {
//            concert.updateStatus(ConcertStatus.DRAFT);
//            return;
//        }

        // 하나라도 예매 중 회차가 있으면 공연 전체를 예매 가능
        boolean hasOpen = schedules.stream()
                .anyMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.OPEN);

        if (hasOpen) {
            concert.updateStatus(ConcertStatus.AVAILABLE);
            return;
        }

        // 예매 중은 아니지만 오픈 예정 회차가 있으면 공연은 오픈 예정 상태
        boolean hasReady = schedules.stream()
                .anyMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.READY);

        if (hasReady) {
            concert.updateStatus(ConcertStatus.UPCOMING);
            return;
        }

        // 회차가 하나 이상 있고, 그 회차가 모두 마감된 경우만 공연도 마감 처리
        boolean allClosed = schedules.stream()
                .allMatch(schedule -> schedule.getStatus() == ConcertScheduleStatus.CLOSED);

        if (allClosed) {
            concert.updateStatus(ConcertStatus.CLOSED);
            return;
        }

        // 나머지는 아직 공개 전 회차만 있는 상태로 간주
        concert.updateStatus(ConcertStatus.DRAFT);
    }
    
}
