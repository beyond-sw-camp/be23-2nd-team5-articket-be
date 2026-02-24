package com.beyond.ticketing.performer.repository;

import com.beyond.ticketing.performer.domain.PerformerConcertSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerformerConcertScheduleRepository extends JpaRepository<PerformerConcertSchedule, Long> {
    List<PerformerConcertSchedule> findByPerformerId(Long performerId);
    List<PerformerConcertSchedule> findByConcertScheduleId(Long concertScheduleId);
    List<PerformerConcertSchedule> findByConcertScheduleIdAndPerformerId(Long concertScheduleId, Long performerId);
}
