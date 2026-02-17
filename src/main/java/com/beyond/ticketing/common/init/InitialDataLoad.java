package com.beyond.ticketing.common.init;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.repository.MemberRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Transactional
public class InitialDataLoad implements CommandLineRunner {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    @Autowired
    public InitialDataLoad(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }
    @Override
    public void run(String... args) throws Exception {
        if(memberRepository.findByEmail("admin@naver.com").isPresent()){
            return;
        }
        memberRepository.save(Member.builder()
                .name("admin").email("admin@naver.com").role(Role.ADMIN).password(passwordEncoder.encode("12341234"))
                .build());

        if(memberRepository.findByEmail("organizer@naver.com").isPresent()){
            return;
        }
        memberRepository.save(Member.builder()
                .name("organizer").email("organizer@naver.com").role(Role.ORGANIZER).password(passwordEncoder.encode("12341234"))
                .build());
    }
}