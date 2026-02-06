package com.beyond.ticketing.member.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.SocialType;
import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.member.dtos.MemberLoginDto;
import com.beyond.ticketing.member.repository.MemberRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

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
}
