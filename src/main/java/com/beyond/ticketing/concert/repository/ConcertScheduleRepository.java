package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConcertScheduleRepository extends JpaRepository<ConcertSchedule, Long> {
}