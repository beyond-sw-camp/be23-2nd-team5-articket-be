package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ConcertService {

    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;
    private final SeatMapRepository seatMapRepository;


    @Autowired
    public ConcertService(ConcertRepository concertRepository, MemberRepository memberRepository, SeatMapRepository seatMapRepository) {
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
        this.seatMapRepository = seatMapRepository;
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
                .orElseThrow(() -> new EntityNotFoundException("가입된 회원이 아닙니다."));

        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId())
                .orElseThrow(() -> new EntityNotFoundException("좌석맵이 존재하지 않습니다."));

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
}
