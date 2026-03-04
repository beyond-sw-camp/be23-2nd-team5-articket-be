package com.beyond.ticketing.concert.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.beyond.ticketing.concert.domain.*;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.*;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.dtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.*;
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
        Specification<Concert> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dto != null) {
                if (dto.getKeyword() != null && !dto.getKeyword().isBlank()) {
                    predicates.add(cb.like(root.get("title"), "%" + dto.getKeyword().trim() + "%"));
                }

                if (dto.getCategories() != null && !dto.getCategories().isEmpty()) {
                    List<ConcertCategory> catList = dto.getCategories().stream()
                            .map(c -> ConcertCategory.valueOf(c.toUpperCase().trim()))
                            .collect(Collectors.toList());
                    predicates.add(root.get("category").in(catList));
                } else if (dto.getCategory() != null && !dto.getCategory().isBlank()) {
                    predicates.add(cb.equal(root.get("category"), ConcertCategory.valueOf(dto.getCategory().toUpperCase().trim())));
                }

                // status 필터 (정확일치) - status가 enum이면 타입 맞춰 변환 필요
                if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
                    if (dto.getStatus().equalsIgnoreCase("UPCOMING")) {
                        // UPCOMING: 첫 공연일이 현재시간보다 이후인 것
                        predicates.add(cb.greaterThan(root.get("scheduleStartDate"), LocalDateTime.now()));
                    } else {
                        predicates.add(cb.equal(root.get("status"), ConcertStatus.valueOf(dto.getStatus().toUpperCase().trim())));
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

                if (dto.getFilterStartDate() != null || dto.getFilterEndDate() != null) {
                    LocalDateTime fStart = dto.getFilterStartDate() != null ? dto.getFilterStartDate() : LocalDateTime.of(1900, 1, 1, 0, 0);
                    LocalDateTime fEnd = dto.getFilterEndDate() != null ? dto.getFilterEndDate() : LocalDateTime.of(2100, 12, 31, 23, 59);

                    Subquery<Long> subquery = query.subquery(Long.class);
                    Root<ConcertSchedule> scheduleRoot = subquery.from(ConcertSchedule.class);
                    subquery.select(scheduleRoot.get("concert").get("id"))
                            .where(cb.and(
                                    cb.equal(scheduleRoot.get("concert").get("id"), root.get("id")),
                                    cb.greaterThanOrEqualTo(scheduleRoot.get("playTime"), fStart),
                                    cb.lessThanOrEqualTo(scheduleRoot.get("playTime"), fEnd)
                            ));
                    predicates.add(cb.exists(subquery));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Concert> concertPage = concertRepository.findAll(spec, pageable);

        return concertPage.map(concert -> {
            ConcertListDto listDto = ConcertListDto.fromEntity(concert);
            if (concert.getSeatMap() != null && concert.getSeatMap().getVenue() != null) {
                listDto.setVenueName(concert.getSeatMap().getVenue().getName());
                if (concert.getSeatMap().getVenue().getVenueAddress() != null) {
                    listDto.setRegion(concert.getSeatMap().getVenue().getVenueAddress().getSido());
                }
            }
            List<ConcertSchedule> schedules = scheduleRepository.findByConcertId(concert.getId());
            if (schedules != null && !schedules.isEmpty()) {
                listDto.setScheduleCount(schedules.size());
                listDto.setScheduleStartDate(schedules.stream().map(ConcertSchedule::getPlayTime).min(LocalDateTime::compareTo).orElse(null));
                listDto.setScheduleEndDate(schedules.stream().map(ConcertSchedule::getPlayTime).max(LocalDateTime::compareTo).orElse(null));
            } else {
                listDto.setScheduleCount(0);
            }
            return listDto;
        });
    }

    // 공연 상세조회
    @Transactional(readOnly = true)
    public ConcertDetailDto getDetail(String principal, Long concertId) {
        Concert concert = concertRepository.findById(concertId).orElseThrow(() -> new EntityNotFoundException("공연 없음"));
        if (principal == null && concert.getStatus() != ConcertStatus.PUBLISHED)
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
                Map<String, Long> prices = objectMapper.readValue(basePricePolicy.getConfig(), new TypeReference<Map<String, Long>>() {});
                if (!prices.isEmpty()) {
                    long min = prices.values().stream().mapToLong(v -> v).min().orElse(0);
                    long max = prices.values().stream().mapToLong(v -> v).max().orElse(0);
                    if (min == max) priceRange = String.format("%,d원", min);
                    else priceRange = String.format("%,d원 ~ %,d원", min, max);
                }
            } catch (Exception ignored) {}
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
                .venue(venueDto)
                .priceRange(priceRange)
                .scheduleStartDate(startDate)
                .scheduleEndDate(endDate)
                .durationMinutes(0) // TODO: 엔티티에 필드 추가 필요 시 반영
                .ageLimit(concert.getAgeLimit())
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
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("회원 없음"));
        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId()).orElseThrow(() -> new EntityNotFoundException("배치도 없음"));
        Concert concert = concertRepository.save(dto.toEntity(member, seatMap));
        if (dto.getThumImg() != null && !dto.getThumImg().isEmpty()) {
            concert.updateThumImgUrl(uploadS3ImageForConcert(concert.getId(), dto.getThumImg(), "thumb"));
            concertRepository.save(concert);
        }
    }

    // 공연 수정
    public void update(String principal, Long id, ConcertOrganizerUpdateDto dto) {
        Concert concert = concertRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연 없음"));
        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId()).orElseThrow(() -> new EntityNotFoundException("배치도 없음"));
        if (dto.getNewThumImg() != null && !dto.getNewThumImg().isEmpty()) {
            dto.setThumImgUrl(uploadS3ImageForConcert(id, dto.getNewThumImg(), "thumb"));
        }
        concertRepository.save(dto.toEntity(concert, seatMap));
    }

    // 내 공연 목록 조회
    @Transactional(readOnly = true)
    public Page<ConcertOrganizerListDto> getMyConcerts(String p, Pageable pageable) {
        Member member = memberRepository.findByEmail(p).orElseThrow();
        return concertRepository.findByMember(member, pageable).map(ConcertOrganizerListDto::from);
    }

    // 공연 게시
    public void publish(String p, Long id) {
        Concert c = concertRepository.findById(id).orElseThrow();
        if (!c.getMember().getEmail().equals(p)) throw new RuntimeException("권한 없음");
        c.publish();
    }

    // 공연 판매 요약
    @Transactional(readOnly = true)
    public ConcertStatsDto getStats(String p, Long id) {
        Concert c = concertRepository.findById(id).orElseThrow();
        long total = c.getSeatMap().getSectionList().stream().mapToLong(SeatSection::getTotalSeats).sum();
        return ConcertStatsDto.builder().concertId(id).title(c.getTitle()).totalSeats(total).availableSeats(total).build();
    }

    // concertId에 따른 회차 생성
    public ConcertScheduleResponseDto createSchedule(Long id, ConcertScheduleRequestDto dto) {
        Concert c = concertRepository.findById(id).orElseThrow();
        ConcertSchedule s = scheduleRepository.save(ConcertSchedule.builder().concert(c).playTime(dto.getPlayTime()).bookingStart(dto.getBookingStart()).bookingEnd(dto.getBookingEnd()).status(dto.getStatus() != null ? dto.getStatus() : ConcertScheduleStatus.DRAFT).build());

        ConcertPolicy policy = concertPolicyRepository.findByConcertIdAndType(id, PolicyType.BASE_PRICE).orElseThrow(() -> new IllegalStateException("가격 정책 없음"));
        Map<String, Long> pm;
        try {
            pm = objectMapper.readValue(policy.getConfig(), new TypeReference<Map<String, Long>>() {
            });
        } catch (Exception e) {
            throw new RuntimeException("가격 정책 파싱 실패");
        }

        createSeats(s, seatDefinitionRepository.findBySeatMapId(c.getSeatMap().getId()), pm);
        if (dto.getConcertDetailImgs() != null) {
            for (MultipartFile img : dto.getConcertDetailImgs()) {
                if (!img.isEmpty()) s.addDetailImageUrl(uploadS3Image(s.getId(), img, "detail"));
            }
        }
        return toResponseDto(s);
    }

    // 여러 날짜 일괄 회차 생성
    public List<ConcertScheduleResponseDto> createBulkSchedules(Long id, BulkScheduleCreateDto dto) {
        Concert c = concertRepository.findById(id).orElseThrow();
        List<ConcertSchedule> saved = scheduleRepository.saveAll(dto.getPlayTimes().stream().map(pt -> ConcertSchedule.builder().concert(c).playTime(pt).bookingStart(dto.getBookingStart()).bookingEnd(dto.getBookingEnd()).status(dto.getStatus() != null ? dto.getStatus() : ConcertScheduleStatus.DRAFT).build()).collect(Collectors.toList()));

        ConcertPolicy policy = concertPolicyRepository.findByConcertIdAndType(id, PolicyType.BASE_PRICE).orElseThrow();
        Map<String, Long> pm;
        try {
            pm = objectMapper.readValue(policy.getConfig(), new TypeReference<Map<String, Long>>() {
            });
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        List<SeatDefinition> defs = seatDefinitionRepository.findBySeatMapId(c.getSeatMap().getId());
        for (ConcertSchedule s : saved) createSeats(s, defs, pm);
        return saved.stream().map(this::toResponseDto).collect(Collectors.toList());
    }

    // 회차 수정 - 중복 검증 추가 및 완성
    public ConcertScheduleResponseDto updateSchedule(Long id, ConcertScheduleUpdateRequestDto dto) {
        ConcertSchedule s = scheduleRepository.findById(id).orElseThrow();
        s.updateSchedule(dto.getPlayTime(), dto.getBookingStart(), dto.getBookingEnd(), dto.getStatus());
        if (dto.getNewDetailImgs() != null) {
            List<String> urls = new ArrayList<>();
            for (MultipartFile img : dto.getNewDetailImgs()) {
                if (!img.isEmpty()) urls.add(uploadS3Image(id, img, "detail"));
            }
            s.replaceDetailImages(urls);
        }
        return toResponseDto(s);
    }

    // 회차 삭제
    public void deleteSchedule(Long id) {
        if (seatRepository.existsByScheduleIdAndSeatStatus(id, SeatStatus.SOLD)) throw new RuntimeException("판매됨");
        scheduleRepository.deleteById(id);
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
        Concert c = concertRepository.findById(id).orElseThrow();
        return toPolicyResDto(concertPolicyRepository.save(ConcertPolicy.builder().type(dto.getType()).config(dto.getConfig()).concert(c).build()));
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

    // 주문 상세 조회 (매니저용)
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
        List<OrderSeatDetailDto> sd = o.getOrderList().stream().map(od -> OrderSeatDetailDto.builder().id(od.getSeat().getId()).price(od.getSeat().getPrice()).seatDefName(od.getSeat().getSeatDefinition().getSeatSection().getName() + od.getSeat().getSeatDefinition().getRowNo() + od.getSeat().getSeatDefinition().getSeatNo()).version(od.getSeat().getVersion()).build()).collect(Collectors.toList());
        return OrderDto.builder().scheduleDate(o.getScheduleDate()).concertName(o.getConcertName()).amount(o.getAmount()).seatDetails(sd).status(o.getStatus()).venueName(o.getVenueName()).concertUrl(o.getConcertUrl()).build();
    }

    // 정책 수정
    public ConcertPolicyResDto updatePolicy(Long id, ConcertPolicyCreateDto dto) {
        ConcertPolicy p = concertPolicyRepository.findById(id).orElseThrow();
        p.update(dto.getConfig());
        return toPolicyResDto(p);
    }

    // 정책 삭제
    public void deletePolicy(Long id) {
        concertPolicyRepository.deleteById(id);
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
            throw new RuntimeException(e);
        }
        return s3Client.utilities().getUrl(b -> b.bucket(bucket).key(fn)).toExternalForm();
    }

    private String uploadS3ImageForConcert(Long id, MultipartFile img, String type) {
        String fn = "concert-" + id + "-" + type + "-" + UUID.randomUUID();
        try {
            s3Client.putObject(PutObjectRequest.builder().bucket(bucket).key(fn).contentType(img.getContentType()).build(), RequestBody.fromBytes(img.getBytes()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return s3Client.utilities().getUrl(b -> b.bucket(bucket).key(fn)).toExternalForm();
    }

    // 스케줄 응답 DTO 변환
    private ConcertScheduleResponseDto toResponseDto(ConcertSchedule s) {
        List<Object[]> counts = seatRepository.countAvailableSeatsByGrade(s.getId());
        Map<String, Long> availabilityByGrade = counts.stream()
                .collect(Collectors.toMap(
                        row -> (String) row[0],
                        row -> (Long) row[1]
                ));

        return ConcertScheduleResponseDto.builder()
                .id(s.getId())
                .playTime(s.getPlayTime())
                .bookingStart(s.getBookingStart())
                .bookingEnd(s.getBookingEnd())
                .status(s.getStatus())
                .concertThumbImgUrl(s.getConcertThumbImgUrl())
                .concertDetailImgUrls(new ArrayList<>(s.getConcertDetailImgUrls()))
                .availabilityByGrade(availabilityByGrade)
                .build();
    }

    // 좌석(Seat) 일괄 생성 메서드
    private void createSeats(ConcertSchedule s, List<SeatDefinition> defs, Map<String, Long> pm) {
        seatRepository.saveAll(defs.stream().map(def -> Seat.builder().schedule(s).seatDefinition(def).seatStatus(SeatStatus.AVAILABLE).price(pm.get(def.getGradeDefault())).version(0L).build()).collect(Collectors.toList()));
    }

    // 스케줄 중복 확인 메서드
    private void validateScheduleOverlap(Long mid, LocalDateTime pt, Long ex) {
        if (scheduleRepository.existsSchedules(mid, pt.toLocalDate().atStartOfDay(), pt.toLocalDate().atTime(LocalTime.MAX), ex))
            throw new RuntimeException("중복");
    }
}
