package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.member.domain.Member;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConcertRepository extends JpaRepository<Concert, Long> {
    Page<Concert> findAll(Specification<Concert> specification, Pageable pageable);

    // 내 공연 목록
    List<Concert> findByMember(Member member);
}
