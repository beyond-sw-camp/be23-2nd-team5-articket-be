package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.crossstore.ChangeSetPersister;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class ConcertOrganizerService {
    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;
    private final SeatMapRepository seatMapRepository;

    @Autowired
    public ConcertOrganizerService(ConcertRepository concertRepository, MemberRepository memberRepository, SeatMapRepository seatMapRepository) {
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
        this.seatMapRepository = seatMapRepository;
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
                .orElseThrow(() -> new EntityNotFoundException("좌석 배치도를 찾을 수 없습니다: " + dto.getSeatMapId()));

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
