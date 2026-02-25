package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.payment.domain.Ordering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
@Repository
public interface OrderRepository extends JpaRepository<Ordering,Long> {
    Optional<Ordering> findByUuid(String uuid);
    List<Ordering> findByMember(Member member);
    Page<Ordering> findAll(Specification<Ordering> specification, Pageable pageable);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "JOIN s.schedule sc " +
            "WHERE sc.concert.id = :concertId")
    Page<Ordering> findByConcertId(@Param("concertId") Long concertId, Pageable pageable);
}
