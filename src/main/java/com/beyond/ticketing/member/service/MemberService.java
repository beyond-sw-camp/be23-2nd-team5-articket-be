package com.beyond.ticketing.member.service;
import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.OrganizerStatus;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.domain.DuplicateSocialEmailException;
import com.beyond.ticketing.member.domain.SocialType;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.dtos.*;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.member.dtos.MemberDetailDto;
import com.beyond.ticketing.member.dtos.MemberLoginDto;
import com.beyond.ticketing.concert.dtos.ConcertOrganizerListDto;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.dtos.OrderDto;
import com.beyond.ticketing.payment.dtos.OrderSearchDto;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.payment.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;
    private final UserConcertRepository userConcertRepository;
    private final com.beyond.ticketing.concert.repository.ConcertRepository concertRepository;
    private final SseAlarmService sseAlarmService;
    private final RedisTemplate<String, String> redisTemplate;

    public MemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder, OrderRepository orderRepository, PaymentService paymentService, UserConcertRepository userConcertRepository, com.beyond.ticketing.concert.repository.ConcertRepository concertRepository, SseAlarmService sseAlarmService, RedisTemplate<String, String> redisTemplate) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
        this.userConcertRepository = userConcertRepository;
        this.concertRepository = concertRepository;
        this.sseAlarmService = sseAlarmService;
        this.redisTemplate = redisTemplate;
    }
    public Long save(@Valid MemberCreateDto dto) {
        // 재가입 허용하기 위함
        Optional<Member> optMember = memberRepository.findByEmailAndDelYn(dto.getEmail(), Member.DEL_YN_NO);
        if(optMember.isPresent()){
            throw new IllegalArgumentException("email중복입니다.");
        }
        Member member = dto.toEntity(passwordEncoder.encode(dto.getPassword()));
        memberRepository.save(member);
        return member.getId();
    }
    public Member login(MemberLoginDto dto) {
        Optional<Member> member = memberRepository.findByEmailAndDelYn(dto.getEmail(), Member.DEL_YN_NO);
        boolean login = true;
        if (member.isPresent()) {
            if (!passwordEncoder.matches(dto.getPassword(), member.get().getPassword())) {
                login = false;
            }
        } else {
            login = false;
        }
        if (!login) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 일치하지 않습니다.");
        }
        return member.get();
    }
    @Transactional(readOnly=true)
    public Member getMemberBySocialId(String socialId) {
        Member member = memberRepository.findBySocialIdAndDelYn(socialId, Member.DEL_YN_NO).orElse(null);
        return member;
    }

    public Member createOauth(String socialId, String email, SocialType socialType) {
        //구글, 카카오로그인시 이메일이 중복될 수 있으므로 에러처리
        Optional<Member> member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO);
        if(member.isPresent()&& member.get().getSocialType()!=null){
            if(member.get().getSocialType().equals(SocialType.GOOGLEKAKAO)) {
                return member.get();// 이미 통합된 계정 → 로그인 허용
            }
            else {
                // 충돌 → 에러
                throw new DuplicateSocialEmailException("다른 소셜로그인에 중복된 이메일이 있습니다. 로그인 후 통합로그인으로 전환하시겠습니까?");
            }
        }
        //회원가입
        Member createdMember = Member.builder()
                .email(email)
                .socialType(socialType)
                .socialId(socialId)
                .build();
        memberRepository.save(createdMember);
        return createdMember;
    }


    @Transactional(readOnly=true)
    public Page<MemberDetailDto> findAll(Pageable pageable, MemberDetailDto searchDto) {
        Specification<Member> specification = new Specification<Member>() {
            @Override//역할, 이메일 기준 검색 어드민 제외
            public Predicate toPredicate(Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicateList = new ArrayList<>();
                predicateList.add(criteriaBuilder.notEqual(root.get("role"), Role.ADMIN));

                if (searchDto.getRole() != null) {
                    if (searchDto.getRole() == Role.ORGANIZER) {
                        // 주최자 탭: 권한이 ORGANIZER이거나, 승인 대기/반려 중인(status != NONE) 사용자 모두 포함
                        Predicate roleOrganizer = criteriaBuilder.equal(root.get("role"), Role.ORGANIZER);
                        Predicate statusNotNone = criteriaBuilder.notEqual(root.get("organizerStatus"), OrganizerStatus.NONE);
                        predicateList.add(criteriaBuilder.or(roleOrganizer, statusNotNone));
                    } else if (searchDto.getRole() == Role.USER) {
                        // 일반 유저 탭: 권한이 USER이고, 주최자 신청을 하지 않은(status == NONE) 사용자만 포함
                        predicateList.add(criteriaBuilder.equal(root.get("role"), Role.USER));
                        predicateList.add(criteriaBuilder.equal(root.get("organizerStatus"), OrganizerStatus.NONE));
                    }
                }

                if (searchDto.getEmail() != null) {
                    predicateList.add(criteriaBuilder.like(root.get("email"), "%" + searchDto.getEmail() + "%"));
                }
                if (searchDto.getSocialType() != null) {
                    predicateList.add(criteriaBuilder.equal(root.get("socialType"), searchDto.getSocialType()));
                }

                Predicate[] predicateArr = new Predicate[predicateList.size()];
                for (int i = 0; i < predicateArr.length; i++) {
                    predicateArr[i] = predicateList.get(i);
                }
                return criteriaBuilder.and(predicateArr);
            }
        };
        Page<Member> memberList = memberRepository.findAll(specification, pageable);
        return memberList.map(m -> MemberDetailDto.fromEntity(m));
    }
    @Transactional(readOnly=true)
    public MemberDetailDto findById(Long id) {
        Member member = memberRepository.findById(id).orElseThrow(()->new EntityNotFoundException("사용자가 없습니다."));
        return MemberDetailDto.fromEntity(member);
    }
    @Transactional(readOnly=true)
    public void isVerified() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        if(member.getAgeVerifiedAt()==null){
            throw new NullPointerException("본인인증되지 않은 사용자입니다.");
        }
    }
    // 본인인증(이니시스 인증) 완료 후 호출되는 메서드
    // 외부 본인인증 결과를 현재 로그인 회원 정보에 반영하는 서비스 메서드
    public void updateProfile(ProfileDto profileDto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member =  memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));

        ProfileDto.VerifiedCustomer verifiedCustomer = profileDto.getVerifiedCustomer();
        if (verifiedCustomer == null) {
            throw new IllegalArgumentException("본인인증 정보가 없습니다.");
        }

        member.updateVerifiedProfile(
                verifiedCustomer.getName(),
                verifiedCustomer.getBirthDate(),
                verifiedCustomer.getPhoneNumber()
        );
    }

    public MemberDetailDto findByEmail(String email) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO).orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        MemberDetailDto dto = MemberDetailDto.fromEntity(member);
        dto.setViewingCount(orderRepository.countByMember(member));
        return dto;
    }

    public void approveOrganizer(Long userId) {
        Member member = memberRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.approveOrganizer();

        // 사용자에게 승인 알림
        try {
            sseAlarmService.sendAdminNotification(
                    member.getId(),
                    "ORGANIZER_APPROVED",
                    "주최자 권한 신청이 승인되었습니다. 이제 공연을 등록하실 수 있습니다.",
                    "/organizer/dashboard"
            );
        } catch (Exception e) {
            log.error("Failed to send organizer approval SSE", e);
        }
    }

    public void rejectOrganizer(Long userId) {
        Member member = memberRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.rejectOrganizer();

        // 사용자에게 반려 알림
        try {
            sseAlarmService.sendAdminNotification(
                    member.getId(),
                    "ORGANIZER_REJECTED",
                    "주최자 권한 신청이 반려되었습니다. 사유는 고객센터로 문의해 주세요.",
                    "/mypage"
            );
        } catch (Exception e) {
            log.error("Failed to send organizer rejection SSE", e);
        }
    }

    public void requestOrganizer() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.setPendingOrganizer();

        // 관리자들에게 신청 알림
        try {
            List<Member> admins = memberRepository.findByRole(Role.ADMIN);
            for (Member admin : admins) {
                sseAlarmService.sendAdminNotification(
                        admin.getId(),
                        "ORGANIZER_REQUEST",
                        String.format("새로운 주최자 권한 신청이 도착했습니다. (이메일: %s)", member.getEmail()),
                        "/admin/users" // 관리자 페이지 사용자 관리로 이동
                );
            }
        } catch (Exception e) {
            log.error("Failed to send organizer request SSE to admins", e);
        }
    }

    @Transactional(readOnly = true)
    public Page<MemberDetailDto> getPendingOrganizers(Pageable pageable) {
        return memberRepository.findByOrganizerStatus(OrganizerStatus.PENDING, pageable)
                .map(MemberDetailDto::fromEntity);
    }

    public Page<OrderDto> orders(Pageable pageable, Integer period, String email) {
        MemberDetailDto member = findByEmail(email);
        OrderSearchDto searchDto = OrderSearchDto.builder()
                .period(period)
                .memberId(member.getId())
                .build();
        return paymentService.findAll(pageable, searchDto);
    }

    public void updateMyInfo(MemberUpdateDto dto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member =  memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.updateInfo(dto.getName(), dto.getPhoneNumber());
    }

    @Transactional(readOnly = true)
    public List<GenreStatDto> getGenreStats() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        List<Object[]> results = orderRepository.countOrdersByCategory(member);

        long totalOrders = results.stream().mapToLong(r -> (Long) r[1]).sum();

        return results.stream().map(r -> {
            ConcertCategory category = (ConcertCategory) r[0];
            Long count = (Long) r[1];
            double percentage = totalOrders > 0 ? (double) count / totalOrders * 100 : 0;
            return GenreStatDto.builder()
                    .category(category)
                    .categoryLabel(category.getDescription())
                    .count(count)
                    .percentage(Math.round(percentage * 10.0) / 10.0)
                    .build();
        }).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<ActivityDto> getRecentActivities(Pageable pageable) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));

        List<ActivityDto> activities = new ArrayList<>();

        // 1. Bookings (Orders)
        List<Ordering> orders = orderRepository.findByMember(member);
        for (Ordering order : orders) {
            activities.add(ActivityDto.builder()
                    .type("BOOKING")
                    .typeLabel("예매 완료")
                    .concertId(order.getConcertId())
                    .concertTitle(order.getConcertName())
                    .createdAt(order.getCreated_time())
                    .build());
        }

        // 2. Likes
        List<UserConcert> likes = userConcertRepository.findByMemberAndIsLikedTrue(member);
        for (UserConcert like : likes) {
            activities.add(ActivityDto.builder()
                    .type("LIKE")
                    .typeLabel("관심 등록")
                    .concertId(like.getConcert().getId())
                    .concertTitle(like.getConcert().getTitle())
                    .createdAt(like.getCreated_time())
                    .build());
        }

        // 3. Reviews
        List<UserConcert> reviews = userConcertRepository.findByMemberAndReviewContentIsNotNull(member);
        for (UserConcert review : reviews) {
            activities.add(ActivityDto.builder()
                    .type("REVIEW")
                    .typeLabel("리뷰 작성")
                    .concertId(review.getConcert().getId())
                    .concertTitle(review.getConcert().getTitle())
                    .createdAt(review.getCreated_time())
                    .build());
        }

        // Sort by createdAt DESC
        activities.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));

        // Manual Pagination
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), activities.size());
        
        if (start > activities.size()) {
            return new PageImpl<>(Collections.emptyList(), pageable, activities.size());
        }

        return new PageImpl<>(activities.subList(start, end), pageable, activities.size());
    }

    @Transactional(readOnly = true)
    public Page<ConcertOrganizerListDto> getConcertsByMember(Long memberId, Pageable pageable) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        return concertRepository.findByMember(member, pageable)
                .map(ConcertOrganizerListDto::from);
    }
    public Member mergeSocial(String email) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(()->new EntityNotFoundException("회원이 없습니다."));
        member.updateSocialType(SocialType.GOOGLEKAKAO);
        memberRepository.save(member);
        return member;
    }
    // 탈퇴
    @Transactional
    public void deleteMyAccount() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        // refresh token 무효화
        redisTemplate.delete(email);
        member.softDelete();
    }
}
