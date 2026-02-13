package com.beyond.ticketing.member.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.SocialType;
import com.beyond.ticketing.member.dtos.LikePerformerDto;
import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.member.dtos.MemberDetailDto;
import com.beyond.ticketing.member.dtos.MemberLoginDto;
import com.beyond.ticketing.member.repository.MemberRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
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

    public MemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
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
            @Override
            public Predicate toPredicate(Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicateList = new ArrayList<>();
                if (searchDto.getRole() != null) {
                    predicateList.add(criteriaBuilder.equal(root.get("role"), searchDto.getRole()));
                }
                if (searchDto.getAgeVerifiedAt() != null) {
                    predicateList.add(criteriaBuilder.like(root.get("ageVerifiedAt"), "%"+searchDto.getAgeVerifiedAt()+"%"));
                }
                if (searchDto.getPhoneNumber() != null) {
                    predicateList.add(criteriaBuilder.equal(root.get("phoneNumber"),searchDto.getPhoneNumber()));
                }
                if (searchDto.getNickName() != null) {
                    predicateList.add(criteriaBuilder.like(root.get("nickName"), "%" + searchDto.getNickName() + "%"));
                }
                if (searchDto.getEmail() != null) {
                    predicateList.add(criteriaBuilder.like(root.get("email"), "%" + searchDto.getEmail() + "%"));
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

}
