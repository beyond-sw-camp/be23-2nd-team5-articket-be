package com.beyond.ticketing.performer.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.performer.domain.PerformerMember;
import com.beyond.ticketing.performer.dtos.PerformerCreateDto;
import com.beyond.ticketing.performer.dtos.PerformerMemberListDto;
import com.beyond.ticketing.performer.repository.MemberPerformerRepository;
import com.beyond.ticketing.performer.repository.PerformerRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class PerformerService {
    private final MemberRepository memberRepository;
    private final PerformerRepository performerRepository;
    private final MemberPerformerRepository memberPerformerRepository;
    @Autowired public PerformerService(MemberRepository memberRepository, PerformerRepository performerRepository, MemberPerformerRepository memberPerformerRepository) {
        this.memberRepository = memberRepository;
        this.performerRepository = performerRepository;
        this.memberPerformerRepository = memberPerformerRepository;
    }
    public Long save(@Valid PerformerCreateDto dto) {
        Performer performer = performerRepository.save(dto.toEntity());
        return performer.getId();
    }
    public void like(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id).orElseThrow(()-> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer,member);
        if(!performerMember.isPresent()){
            memberPerformerRepository.save(PerformerMember.builder()
                    .performer(performer).member(member).build());
        }
    }
    public void deleteLike(Long id) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        Performer performer = performerRepository.findById(id).orElseThrow(()-> new EntityNotFoundException("공연자가 없습니다."));
        Optional<PerformerMember> performerMember = memberPerformerRepository.findByPerformerAndMember(performer,member);
        if(performerMember.isPresent())memberPerformerRepository.delete(performerMember.get());
    }
    public List<PerformerMemberListDto> likeList() {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()-> new EntityNotFoundException("사용자가 없습니다."));
        List<PerformerMember> perfomerMemberList =  memberPerformerRepository.findByMember(member);
        return perfomerMemberList.stream().map(pm-> PerformerMemberListDto.builder()
                .performerId(pm.getPerformer().getId())
                .memberId(pm.getMember().getId()).build()).collect(Collectors.toList());
    }
}
