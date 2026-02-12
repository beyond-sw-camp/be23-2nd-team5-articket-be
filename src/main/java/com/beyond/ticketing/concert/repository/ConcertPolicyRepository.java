package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConcertPolicyRepository extends JpaRepository<ConcertPolicy, Long> {
    // 특정 콘서트 정책 목록
    List<ConcertPolicy> findByConcertId(Long concertId);
    // 정책 존재 여부
    boolean existsByConcertIdAndType(Long concertId, String type);
}
