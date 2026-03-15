package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.dtos.AvailableDatesResDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleDetailDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleSeatMapDetailDto;
import com.beyond.ticketing.concert.dtos.ConcertScheduleSeatStatusResponseDto;
import com.beyond.ticketing.concert.dtos.SeatSectionDto;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.seat.domain.*;
import com.beyond.ticketing.seat.dto.seatDto.SeatResDto;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.venue.domain.Venue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import org.springframework.security.authorization.AuthorizationDeniedException;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ConcertScheduleService {
    private final ConcertScheduleRepository concertScheduleRepository;
    private final SeatRepository seatRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final MemberRepository memberRepository;

    @Autowired
    public ConcertScheduleService(ConcertScheduleRepository concertScheduleRepository, SeatRepository seatRepository, StringRedisTemplate stringRedisTemplate, MemberRepository memberRepository) {
        this.concertScheduleRepository = concertScheduleRepository;
        this.seatRepository = seatRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.memberRepository = memberRepository;
    }

    /* ******************* COMMON ******************* */
    // 회차 상세 조회
    @Transactional(readOnly = true)
    public ConcertScheduleDetailDto getScheduleDetail(Long scheduleId) {
        ConcertSchedule schedule = concertScheduleRepository.findDetailById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회차입니다."));

        Concert concert = schedule.getConcert();
        SeatMap seatMap = concert.getSeatMap();
        Venue venue = seatMap.getVenue();
        List<SeatSection> seatSections = seatMap.getSectionList();
        List<Seat> seats = seatRepository.findByScheduleId(scheduleId);

        return ConcertScheduleDetailDto.builder()
                .id(schedule.getId())
                .playTime(schedule.getPlayTime())
                .bookingStart(schedule.getBookingStart())
                .bookingEnd(schedule.getBookingEnd())
                .status(schedule.getStatus())
                .concertThumbImgUrl(schedule.getConcertThumbImgUrl())
                .concertDetailImgUrls(new ArrayList<>(schedule.getConcertDetailImgUrls()))
                .createdAt(schedule.getCreatedAt())
                .updatedAt(schedule.getUpdatedAt())
                // 연관 정보
                .concertId(concert.getId())
                .concertTitle(concert.getTitle())
                .venueName(venue.getName())
                // 판매 현황
                // 판매 현황
                .totalSeats(seatSections.stream()
                        .mapToInt(SeatSection::getTotalSeats).sum())
                .reservedSeats((int) seats.stream().filter(Seat::isReserved).count())
                .availableSeats(seats.size() - (int) seats.stream().filter(Seat::isReserved).count())
                .bookingRate(calculateBookingRate(seats))
                // 가격 정보
                .minPrice(seats.stream()
                        .filter(s -> !s.isReserved())
                        .mapToLong(Seat::getPrice)
                        .min()
                        .orElse(0))
                .maxPrice(seats.stream()
                        .filter(s -> !s.isReserved())
                        .mapToLong(Seat::getPrice)
                        .max()
                        .orElse(0))
                .build();
    }

    // 회차 좌석맵 조회(배치도+섹션)
    @Transactional(readOnly = true)
    public ConcertScheduleSeatMapDetailDto getSeatMap(Long scheduleId) {
        ConcertSchedule schedule = concertScheduleRepository.findDetailById(scheduleId).orElseThrow();
        SeatMap seatMap = schedule.getConcert().getSeatMap();

        List<SeatSectionDto> sections = seatMap.getSectionList().stream()
                .map(this::convertToSectionDto)
                .collect(Collectors.toList());

        return ConcertScheduleSeatMapDetailDto.builder()
                .seatMapId(seatMap.getId())
                .seatMapName(seatMap.getName())
                .venueName(seatMap.getVenue().getName())
                .sections(sections)
                .totalSeats(sections.stream().mapToInt(SeatSectionDto::getTotalSeats).sum())
                .stageX(seatMap.getStageX())
                .stageY(seatMap.getStageY())
                .stageWidth(seatMap.getStageWidth())
                .stageHeight(seatMap.getStageHeight())
                .stageRotation(seatMap.getStageRotation())
                .stageListJson(seatMap.getStageListJson())
                .build();
    }

    // 좌석 상태 조회
    @Transactional(readOnly = true)
    public List<SeatResDto> findSeatsBySchedule(Long scheduleId, String email) {

        // 1. 스케줄 존재 여부 확인
        ConcertSchedule schedule = concertScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 공연 날짜입니다 "));

        // 2. 연령 제한 확인
        Concert concert = schedule.getConcert();
        int ageLimit = concert.getAgeLimit();
        if (ageLimit > 0) {
            if (email == null) {
                throw new AuthorizationDeniedException("연령 제한이 있는 공연입니다. 로그인 후 이용해 주세요.", () -> false);
            }
            Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                    .orElseThrow(() -> new IllegalArgumentException("사용자 정보를 찾을 수 없습니다."));

            if (member.getAgeVerifiedAt() == null) {
                throw new AuthorizationDeniedException("연령 인증이 되지 않은 사용자입니다.", () -> false);
            }

            int userAge = Period.between(member.getAgeVerifiedAt(), LocalDate.now()).getYears();
            if (userAge < ageLimit) {
                throw new AuthorizationDeniedException("관람 가능한 연령이 아닙니다. (공연 연령 제한: " + ageLimit + "세)", () -> false);
            }
        }
        
        // 3. 해당 스케줄의 모든 좌석을 N+1 없이 한 번에 조회
        List<Seat> seats = seatRepository.findByScheduleIdWithDetails(scheduleId);
        // 4. DTO로 변환 + Redis 선점 상태 오버라이드 - 일괄조회
        List<String> takenKeys = seats.stream()
                .map(seat -> "seat:taken:" + seat.getId())
                .toList();

        List<String> takenValues = stringRedisTemplate.opsForValue().multiGet(takenKeys);

        Set<Long> heldSeatIds = new HashSet<>();
        if (takenValues != null) {
            for (int i = 0; i < takenValues.size(); i++) {
                if (takenValues.get(i) != null) {
                    heldSeatIds.add(seats.get(i).getId());
                }
            }
        }
        
        return seats.stream()
                .map(seat -> {
                    SeatResDto dto = SeatResDto.fromEntity(seat);
                    if (dto.getStatus() == SeatStatus.AVAILABLE && heldSeatIds.contains(seat.getId())) {
                        dto.setStatus(SeatStatus.HELD);
                    }
                    return dto;
                })
                .toList();
    }

    // 캘린더용: 공연의 날짜별 회차 목록 조회
    @Transactional(readOnly = true)
    public AvailableDatesResDto getAvailableDates(Long concertId) {
        List<ConcertSchedule> schedules = concertScheduleRepository.findByConcertId(concertId);

        // 날짜(String) → 해당 날짜의 회차 슬롯 목록
        Map<String, List<AvailableDatesResDto.ScheduleSlotDto>> schedulesByDate = schedules.stream()
                .collect(Collectors.groupingBy(
                        cs -> cs.getPlayTime().toLocalDate().toString(),
                        Collectors.mapping(cs -> AvailableDatesResDto.ScheduleSlotDto.builder()
                                .scheduleId(cs.getId())
                                .playTime(cs.getPlayTime().toLocalTime())
                                .status(cs.getStatus())
                                .build(), Collectors.toList())
                ));

        List<LocalDate> availableDates = schedules.stream()
                .map(cs -> cs.getPlayTime().toLocalDate())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        return AvailableDatesResDto.builder()
                .availableDates(availableDates)
                .schedulesByDate(schedulesByDate)
                .build();
    }

    /* ******************* PRIVATE UTILS ******************* */
    /**
     * 좌석 예약률 계산 (소수점 1자리로 반올림)
     * @param seats 좌석 리스트
     * @return 예약률 (%)
     */
    private double calculateBookingRate(List<Seat> seats) {
        if (seats.isEmpty()) return 0.0;
        long reservedCount = seats.stream().filter(Seat::isReserved).count();
        return Math.round((reservedCount * 100.0 / seats.size()) * 10) / 10.0;
    }

    /**
     * SeatSection을 DTO로 변환 (최소/최고가 포함)
     * @param section 좌석 섹션
     * @return 섹션 DTO
     */
    private SeatSectionDto convertToSectionDto(SeatSection section) {
        List<Seat> sectionSeats = seatRepository.findBySeatSectionId(section.getId());

        return SeatSectionDto.builder()
                .sectionId(section.getId())
                .sectionName(section.getName())
                .totalSeats(section.getTotalSeats())
                .rowCount(section.getTotalRow())
                .seatsPerRow(section.getSeatsPerRow())
                // 섹션 내 최소/최고가
                .minPrice(sectionSeats.stream()
                        .filter(s -> s.getSeatStatus() == SeatStatus.AVAILABLE)
                        .mapToLong(Seat::getPrice)
                        .min()
                        .orElse(0L))
                .maxPrice(sectionSeats.stream()
                        .filter(s -> s.getSeatStatus() == SeatStatus.AVAILABLE)
                        .mapToLong(Seat::getPrice)
                        .max()
                        .orElse(0L))
                .build();
    }

    /**
     * 특정 회차의 전체 좌석 상태 조회
     * @param scheduleId 회차 ID
     * @return 좌석 상태 리스트
     */
    public List<ConcertScheduleSeatStatusResponseDto> getSeatStatus(Long scheduleId) {
        List<Seat> seats = seatRepository.findByScheduleId(scheduleId);

        return seats.stream()
                .map(this::convertToSeatStatusDto)
                .collect(Collectors.toList());
    }

    /**
     * 개별 좌석을 상태 DTO로 변환
     * @param seat 좌석 엔티티
     * @return 좌석 상태 DTO
     */
    private ConcertScheduleSeatStatusResponseDto convertToSeatStatusDto(Seat seat) {
        SeatDefinition definition = seat.getSeatDefinition();
        SeatSection section = definition.getSeatSection();

        return ConcertScheduleSeatStatusResponseDto.builder()
                .seatId(seat.getId())
                .sectionName(section.getName())
                .row(String.valueOf(definition.getRowNo())) // 숫자 그대로 또는 A,B,C 변환
                .number(String.valueOf(definition.getSeatNo()))
                .seatStatus(seat.getSeatStatus())
                .price(seat.getPrice())
                .build();
    }

    /**
     * 행 번호를 문자로 변환 (현재 숫자 그대로 반환)
     * @param rowNo 행 번호
     * @return 행 문자 (A,B,C 등)
     */
    private String getRowLetter(Integer rowNo) {
        // 1→A, 2→B, 26→Z, 27→AA 등
        return String.valueOf(rowNo); // 숫자 그대로 사용
    }

}
