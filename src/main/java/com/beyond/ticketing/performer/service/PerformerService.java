package com.beyond.ticketing.performer.service;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.performer.domain.PerformerConcertSchedule;
import com.beyond.ticketing.performer.domain.PerformerMember;
import com.beyond.ticketing.performer.dtos.*;
import com.beyond.ticketing.performer.repository.MemberPerformerRepository;
import com.beyond.ticketing.performer.repository.PerformerConcertScheduleRepository;
import com.beyond.ticketing.performer.repository.PerformerRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 공연자(Performer) 및 캐스팅(Casting) 관리 서비스
 *
 * 권한 정보:
 * - COMMON: 모든 사용자 (공연자 및 캐스팅 조회)
 * - MEMBER: 로그인한 회원 (좋아요 기능)
 * - ORGANIZER/ADMIN: 주최자 및 관리자 (공연자 등록, 캐스팅 관리)
 */
@Service
@Transactional
public class PerformerService {
    private final MemberRepository memberRepository;
    private final PerformerRepository performerRepository;
    private final MemberPerformerRepository memberPerformerRepository;
    private final PerformerConcertScheduleRepository performerConcertScheduleRepository;
    private final ConcertScheduleRepository concertScheduleRepository;

    @Autowired
    public PerformerService(MemberRepository memberRepository, PerformerRepository performerRepository,
                            MemberPerformerRepository memberPerformerRepository,
                            PerformerConcertScheduleRepository performerConcertScheduleRepository,
                            ConcertScheduleRepository concertScheduleRepository) {
        this.memberRepository = memberRepository;
        this.performerRepository = performerRepository;
        this.memberPerformerRepository = memberPerformerRepository;
        this.performerConcertScheduleRepository = performerConcertScheduleRepository;
        this.concertScheduleRepository = concertScheduleRepository;
    }

    /* ******************* ORGANIZER / ADMIN ******************* */
    // 공연자 신규 등록
    public Long save(@Valid PerformerCreateDto dto) {
        Performer performer = performerRepository.save(dto.toEntity());
        return performer.getId();
    }

    // 회차별 출연진(캐스팅) 추가
    public Long addCasting(Long scheduleId, PerformerCastingCreateDto dto) {
        Performer performer = performerRepository.findById(dto.getPerformerId())
                .orElseThrow(() -> new EntityNotFoundException("공연자를 찾을 수 없습니다."));

        // 동일한 배역(casting)까지 중복인 경우에만 예외 발생
        List<PerformerConcertSchedule> existingCastings = performerConcertScheduleRepository.findByConcertScheduleIdAndPerformerId(scheduleId, dto.getPerformerId());
        boolean isDuplicate = existingCastings.stream()
                .anyMatch(pcs -> pcs.getCasting().equals(dto.getCasting()));
        
        if (isDuplicate) {
            throw new IllegalStateException("이미 동일한 배역으로 등록된 공연자입니다.");
        }

        PerformerConcertSchedule pcs = PerformerConcertSchedule.builder()
                .concertScheduleId(scheduleId)
                .performer(performer)
                .casting(dto.getCasting())
                .build();

        return performerConcertScheduleRepository.save(pcs).getId();
    }

    // 캐스팅 정보(배역 등) 수정
    public void updateCasting(Long scheduleId, Long performerId, PerformerCastingUpdateDto dto) {
        List<PerformerConcertSchedule> pcsList = performerConcertScheduleRepository.findByConcertScheduleIdAndPerformerId(scheduleId, performerId);
        if (pcsList.isEmpty()) {
            throw new EntityNotFoundException("캐스팅 정보를 찾을 수 없습니다.");
        }
        // 여러 배역 중 첫 번째 정보를 수정하거나 정책에 따라 변경 가능 (현재는 첫 번째 유지)
        pcsList.get(0).updateCasting(dto.getCasting());
    }

    // 출연진 삭제
    public void deleteCasting(Long scheduleId, Long performerId) {
        List<PerformerConcertSchedule> pcsList = performerConcertScheduleRepository.findByConcertScheduleIdAndPerformerId(scheduleId, performerId);
        if (pcsList.isEmpty()) {
            throw new EntityNotFoundException("캐스팅 정보를 찾을 수 없습니다.");
        }
        performerConcertScheduleRepository.deleteAll(pcsList);
    }

    /* ******************* COMMON (SEARCH & EXPLORE) ******************* */
    // 공연자 목록 조회 (이름 검색 및 페이징)
    public Page<PerformerListDto> findAll(String name, Pageable pageable) {
        Page<Performer> performers;
        if (name != null && !name.isEmpty()) {
            performers = performerRepository.findByNameContaining(name, pageable);
        } else {
            performers = performerRepository.findAll(pageable);
        }
        return performers.map(PerformerListDto::fromEntity);
    }

    // 공연자 상세 정보 조회
    public PerformerDetailDto findById(Long id) {
        Performer performer = performerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연자를 찾을 수 없습니다."));
        return PerformerDetailDto.fromEntity(performer);
    }

    // 특정 공연자가 출연하는 공연 목록 조회
    public List<PerformerConcertDto> findConcertsByPerformerId(Long performerId) {
        List<PerformerConcertSchedule> pcsList = performerConcertScheduleRepository.findByPerformerId(performerId);
        List<Long> scheduleIds = pcsList.stream()
                .map(PerformerConcertSchedule::getConcertScheduleId)
                .distinct()
                .collect(Collectors.toList());

        List<ConcertSchedule> schedules = concertScheduleRepository.findAllById(scheduleIds);

        return schedules.stream()
                .map(ConcertSchedule::getConcert)
                .distinct()
                .map(c -> PerformerConcertDto.builder()
                        .id(c.getId())
                        .title(c.getTitle())
                        .thumbImgUrl(schedules.stream()
                                .filter(s -> s.getConcert().getId().equals(c.getId()))
                                .findFirst()
                                .map(ConcertSchedule::getConcertThumbImgUrl)
                                .orElse(null))
                        .build())
                .collect(Collectors.toList());
    }

    // 특정 공연자의 회차별 출연 스케줄 조회
    public List<PerformerScheduleDto> findSchedulesByPerformerId(Long performerId) {
        List<PerformerConcertSchedule> pcsList = performerConcertScheduleRepository.findByPerformerId(performerId);

        return pcsList.stream().map(pcs -> {
            ConcertSchedule schedule = concertScheduleRepository.findById(pcs.getConcertScheduleId())
                    .orElseThrow(() -> new EntityNotFoundException("회차 정보를 찾을 수 없습니다."));
            return PerformerScheduleDto.builder()
                    .id(schedule.getId())
                    .playTime(schedule.getPlayTime())
                    .casting(pcs.getCasting())
                    .concertTitle(schedule.getConcert().getTitle())
                    .build();
        }).collect(Collectors.toList());
    }

    // 특정 회차의 모든 출연진 조회
    public List<PerformerCastingResDto> findCastingsByScheduleId(Long scheduleId) {
        return performerConcertScheduleRepository.findByConcertScheduleId(scheduleId).stream()
                .map(PerformerCastingResDto::fromEntity)
                .collect(Collectors.toList());
    }

    // 특정 회차의 특정 공연자 캐스팅 상세 정보 조회
    public List<PerformerCastingResDto> findCastingDetail(Long scheduleId, Long performerId) {
        List<PerformerConcertSchedule> pcsList = performerConcertScheduleRepository.findByConcertScheduleIdAndPerformerId(scheduleId, performerId);
        if (pcsList.isEmpty()) {
            throw new EntityNotFoundException("캐스팅 정보를 찾을 수 없습니다.");
        }
        return pcsList.stream()
                .map(PerformerCastingResDto::fromEntity)
                .collect(Collectors.toList());
    }

    /* ******************* MEMBER (LIKES) ******************* */

    // 공연자 좋아요
    public void like(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer, member);
        if (!performerMember.isPresent()) {
            memberPerformerRepository.save(PerformerMember.builder()
                    .performer(performer).member(member).build());
        }
    }

    // 좋아요 취소
    public void deleteLike(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer, member);
        if (performerMember.isPresent()) memberPerformerRepository.delete(performerMember.get());
    }

    // 나의 좋아요 공연자 목록 조회
    public List<PerformerMemberListDto> likeList() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        List<PerformerMember> perfomerMemberList = memberPerformerRepository.findByMember(member);
        return perfomerMemberList.stream().map(pm -> PerformerMemberListDto.builder()
                .performerId(pm.getPerformer().getId())
                .memberId(pm.getMember().getId()).build()).collect(Collectors.toList());
    }
}
