package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;


public interface ConcertScheduleRepository extends JpaRepository<ConcertSchedule, Long> {
    @Query("SELECT cs FROM ConcertSchedule cs " +
            "LEFT JOIN FETCH cs.concert c " +
            "WHERE c.id = :concertId " +
            "ORDER BY cs.playTime")
    Page<ConcertSchedule> findByConcertIdWithFetch(@Param("concertId") Long concertId, Pageable pageable);
}