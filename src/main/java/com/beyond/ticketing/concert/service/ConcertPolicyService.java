package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertPolicy;
import com.beyond.ticketing.concert.dtos.ConcertPolicyCreateDto;
import com.beyond.ticketing.concert.dtos.ConcertPolicyResDto;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class ConcertPolicyService {
    
    private final ConcertPolicyRepository concertPolicyRepository;
    private final ConcertRepository concertRepository;

    @Autowired
    public ConcertPolicyService(ConcertPolicyRepository concertPolicyRepository, ConcertRepository concertRepository) {
        this.concertPolicyRepository = concertPolicyRepository;
        this.concertRepository = concertRepository;
    }

    public ConcertPolicyResDto createPolicy(Long concertId, ConcertPolicyCreateDto dto) {
        // 1. 콘서트 존재 확인
        Concert concert = concertRepository.findById(concertId)
            .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 콘서트입니다: " + concertId));
        
        // 2. 중복 정책 방지 (같은 type 이미 있으면 에러)
        if (concertPolicyRepository. existsByConcertIdAndType(concertId, dto.getType())) {
            throw new IllegalArgumentException("이미 동일한 타입의 정책이 등록되어 있습니다: " + dto.getType());
        }
        
        // 3. ConcertPolicy 엔티티 생성
        ConcertPolicy policy = ConcertPolicy.builder()
            .type(dto.getType())
            .config(dto.getConfig())
            .concert(concert)
            .build();
        
        policy = concertPolicyRepository.save(policy);
        
        // 4. DTO 변환
        return ConcertPolicyResDto.builder()
            .id(policy.getId())
            .type(policy.getType())
            .config(policy.getConfig())
            .concertId(concertId)
            .build();
    }
}
