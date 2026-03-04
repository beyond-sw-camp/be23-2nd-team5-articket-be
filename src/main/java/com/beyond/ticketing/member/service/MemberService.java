package com.beyond.ticketing.member.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.OrganizerStatus;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.domain.SocialType;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.member.dtos.MemberDetailDto;
import com.beyond.ticketing.member.dtos.MemberLoginDto;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;

    public MemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder, OrderRepository orderRepository, PaymentService paymentService) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.orderRepository = orderRepository;
        this.paymentService = paymentService;
    }
    public Long save(@Valid MemberCreateDto dto) {
        Optional<Member> optMember = memberRepository.findByEmail(dto.getEmail());
        if(optMember.isPresent()){
            throw new IllegalArgumentException("email중복입니다.");
        }
        Member member = dto.toEntity(passwordEncoder.encode(dto.getPassword()));
        memberRepository.save(member);
        return member.getId();
    }
    public Member login(MemberLoginDto dto) {
        Optional<Member> member = memberRepository.findByEmail(dto.getEmail());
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
        Member member = memberRepository.findBySocialId(socialId).orElse(null);
        return member;
    }

    public Member createOauth(String socialId, String email, SocialType socialType) {
        Member member = Member.builder()
                .email(email)
                .socialType(socialType)
                .socialId(socialId)
                .build();
        memberRepository.save(member);
        return member;
    }
    @Transactional(readOnly=true)
    public Page<MemberDetailDto> findAll(Pageable pageable, MemberDetailDto searchDto) {
        Specification<Member> specification = new Specification<Member>() {
            @Override//역할, 이메일 기준 검색 어드민 제외
            public Predicate toPredicate(Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicateList = new ArrayList<>();
                predicateList.add(criteriaBuilder.notEqual(root.get("role"),"ADMIN"));
                if (searchDto.getRole() != null) {
                    predicateList.add(criteriaBuilder.equal(root.get("role"), searchDto.getRole()));
                }
//                if (searchDto.getAgeVerifiedAt() != null) {
//                    predicateList.add(criteriaBuilder.like(root.get("ageVerifiedAt"), "%"+searchDto.getAgeVerifiedAt()+"%"));
//                }
//                if (searchDto.getPhoneNumber() != null) {
//                    predicateList.add(criteriaBuilder.equal(root.get("phoneNumber"),searchDto.getPhoneNumber()));
//                }
//                if (searchDto.getName() != null) {
//                    predicateList.add(criteriaBuilder.like(root.get("name"), "%" + searchDto.getName() + "%"));
//                }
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
//                Predicate에는 검색조건들이 담길 것이고, 이 Predicate list를 한줄의 predicate로 조립.
                Predicate predicate = criteriaBuilder.and(predicateArr);
                return predicate;
            }
        };
        Page<Member> memberList = memberRepository.findAll(specification, pageable);
//        Page객체안에 Entity->Dto로 쉽게 변환할수있는 편의제공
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
        Member member = memberRepository.findByEmail(email).orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        if(member.getAgeVerifiedAt()==null){
            throw new NullPointerException("본인인증되지 않은 사용자입니다.");
        }
    }

    public void updateProfile(ProfileDto profileDto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        member.updateAgeVerifiedAt(profileDto.getVerifiedCustomer().getBirthDate());
    }

    public MemberDetailDto findByEmail(String email) {
        return MemberDetailDto.fromEntity(memberRepository.findByEmail(email).orElseThrow(()->new EntityNotFoundException("사용자가 없습니다.")));
    }

    public void approveOrganizer(Long userId) {
        Member member = memberRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.approveOrganizer();
    }

    public void rejectOrganizer(Long userId) {
        Member member = memberRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.rejectOrganizer();
    }

    public void requestOrganizer() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        member.setPendingOrganizer();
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
}
