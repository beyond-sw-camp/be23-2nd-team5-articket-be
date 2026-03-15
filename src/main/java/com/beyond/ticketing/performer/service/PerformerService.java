package com.beyond.ticketing.performer.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertPerformer;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.dtos.ConcertMainCastCreateDto;
import com.beyond.ticketing.concert.dtos.ConcertMainCastResDto;
import com.beyond.ticketing.concert.dtos.ConcertMainCastUpdateDto;
import com.beyond.ticketing.concert.repository.ConcertPerformerRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
@Slf4j
public class PerformerService {
    @Value("${aws.s3.bucket}")
    private String bucket;

    private final MemberRepository memberRepository;
    private final PerformerRepository performerRepository;
    private final MemberPerformerRepository memberPerformerRepository;
    private final PerformerConcertScheduleRepository performerConcertScheduleRepository;
    private final ConcertScheduleRepository concertScheduleRepository;
    private final ConcertRepository concertRepository;
    private final ConcertPerformerRepository concertPerformerRepository;
    private final S3Client s3Client;

    @Autowired
    public PerformerService(MemberRepository memberRepository, PerformerRepository performerRepository,
                            MemberPerformerRepository memberPerformerRepository,
                            PerformerConcertScheduleRepository performerConcertScheduleRepository,
                            ConcertScheduleRepository concertScheduleRepository,
                            ConcertRepository concertRepository,
                            ConcertPerformerRepository concertPerformerRepository,
                            S3Client s3Client) {
        this.memberRepository = memberRepository;
        this.performerRepository = performerRepository;
        this.memberPerformerRepository = memberPerformerRepository;
        this.performerConcertScheduleRepository = performerConcertScheduleRepository;
        this.concertScheduleRepository = concertScheduleRepository;
        this.concertRepository = concertRepository;
        this.concertPerformerRepository = concertPerformerRepository;
        this.s3Client = s3Client;
    }

    /* ******************* ORGANIZER / ADMIN ******************* */
    // 공연자 신규 등록
    public Long save(@Valid PerformerCreateDto dto) {
        String profileImgUrl = null;
        if (dto.getProfileImg() != null && !dto.getProfileImg().isEmpty()) {
            profileImgUrl = uploadS3Image(dto.getProfileImg());
        }
        Performer performer = performerRepository.save(dto.toEntity(profileImgUrl));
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
        Member currentMember = resolveCurrentMember();
        return performers.map(performer -> {
            long likeCount = memberPerformerRepository.countByPerformer(performer);
            boolean liked = currentMember != null &&
                    memberPerformerRepository.findByPerformerAndMember(performer, currentMember).isPresent();
            return PerformerListDto.fromEntity(performer, likeCount, liked);
        });
    }

    // 공연자 상세 정보 조회
    public PerformerDetailDto findById(Long id) {
        Performer performer = performerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연자를 찾을 수 없습니다."));
        Member currentMember = resolveCurrentMember();
        long likeCount = memberPerformerRepository.countByPerformer(performer);
        boolean liked = currentMember != null &&
                memberPerformerRepository.findByPerformerAndMember(performer, currentMember).isPresent();
        return PerformerDetailDto.fromEntity(performer, likeCount, liked);
    }

    /**
     * 특정 아티스트가 출연하는 공연 목록 조회 - 공연 레벨 캐스팅(ConcertPerformer) 기준.
     * 기존 회차(PerformerConcertSchedule) 기반에서 변경: 중복 없이 공연 단위로 반환.
     */
    public List<PerformerConcertDto> findConcertsByPerformerId(Long performerId) {
        return concertPerformerRepository.findByPerformerId(performerId).stream()
                .map(cp -> PerformerConcertDto.builder()
                        .id(cp.getConcert().getId())
                        .title(cp.getConcert().getTitle())
                        .thumbImgUrl(cp.getConcert().getThumImgUrl())
                        .build())
                .collect(Collectors.toList());
    }

    /* ─── 공연 레벨 메인 캐스트 (ConcertPerformer) ─────────────────────────── */

    // 공연 메인 캐스트 전체 조회 - 공연 상세 페이지 아티스트 목록
    public List<ConcertMainCastResDto> findMainCastByConcertId(Long concertId) {
        return concertPerformerRepository.findByConcertId(concertId).stream()
                .map(ConcertMainCastResDto::fromEntity)
                .collect(Collectors.toList());
    }

    // 공연 메인 캐스트 추가 (주최자)
    public Long addMainCast(Long concertId, ConcertMainCastCreateDto dto) {
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));
        Performer performer = performerRepository.findById(dto.getPerformerId())
                .orElseThrow(() -> new EntityNotFoundException("아티스트를 찾을 수 없습니다."));

        if (concertPerformerRepository.findByConcertIdAndPerformerId(concertId, dto.getPerformerId()).isPresent()) {
            throw new IllegalStateException("이미 등록된 아티스트입니다.");
        }

        ConcertPerformer cp = ConcertPerformer.builder()
                .concert(concert)
                .performer(performer)
                .roleName(dto.getRoleName())
                .build();
        return concertPerformerRepository.save(cp).getId();
    }

    // 공연 메인 캐스트 역할명 수정 (주최자)
    public void updateMainCast(Long concertId, Long performerId, ConcertMainCastUpdateDto dto) {
        ConcertPerformer cp = concertPerformerRepository.findByConcertIdAndPerformerId(concertId, performerId)
                .orElseThrow(() -> new EntityNotFoundException("해당 아티스트 캐스팅 정보를 찾을 수 없습니다."));
        cp.updateRoleName(dto.getRoleName());
    }

    // 공연 메인 캐스트 삭제 (주최자)
    public void deleteMainCast(Long concertId, Long performerId) {
        ConcertPerformer cp = concertPerformerRepository.findByConcertIdAndPerformerId(concertId, performerId)
                .orElseThrow(() -> new EntityNotFoundException("해당 아티스트 캐스팅 정보를 찾을 수 없습니다."));
        concertPerformerRepository.delete(cp);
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
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer, member);
        if (!performerMember.isPresent()) {
            memberPerformerRepository.save(PerformerMember.builder()
                    .performer(performer).member(member).build());
        }
    }

    // 좋아요 취소
    public void deleteLike(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer, member);
        if (performerMember.isPresent()) memberPerformerRepository.delete(performerMember.get());
    }

    // 나의 좋아요 공연자 목록 조회
    public List<PerformerMemberListDto> likeList() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        List<PerformerMember> perfomerMemberList = memberPerformerRepository.findByMember(member);
        return perfomerMemberList.stream()
                .map(PerformerMemberListDto::fromEntity)
                .collect(Collectors.toList());
    }

    /* ******************* PRIVATE UTILS ******************* */

    // 현재 로그인한 사용자 반환 (비로그인 시 null)
    private Member resolveCurrentMember() {
        String principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        if ("anonymousUser".equals(principal)) {
            return null;
        }
        return memberRepository.findByEmailAndDelYn(principal, Member.DEL_YN_NO).orElse(null);
    }

    private String uploadS3Image(MultipartFile image) {
        String fileName = String.format("performer-profile-%s-%s",
                UUID.randomUUID(), image.getOriginalFilename());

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
}
