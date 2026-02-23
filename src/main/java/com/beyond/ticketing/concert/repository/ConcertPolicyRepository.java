package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertPolicy;
import com.beyond.ticketing.concert.domain.PolicyType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConcertPolicyRepository extends JpaRepository<ConcertPolicy, Long> {
    // 특정 콘서트 정책 목록
    List<ConcertPolicy> findByConcertId(Long concertId);
    // 특정 공연의 특정 정책(예: PRICE) 가져오기
    Optional<ConcertPolicy> findByConcertIdAndType(Long concertId, PolicyType type);
    // 정책 존재 여부
    boolean existsByConcertIdAndType(Long concertId, PolicyType type);
}
