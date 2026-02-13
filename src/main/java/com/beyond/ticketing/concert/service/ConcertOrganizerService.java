package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.dtos.ConcertOrganizerCreateDto;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
                .orElseThrow(() -> new EntityNotFoundException("가입된 회원이 아닙니다."));

        SeatMap seatMap = seatMapRepository.findById(dto.getSeatMapId())
                .orElseThrow(() -> new EntityNotFoundException("좌석맵이 존재하지 않습니다."));

        concertRepository.save(dto.toEntity(member, seatMap));
    }

}
