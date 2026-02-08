package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeatDefinitionRepository extends JpaRepository<SeatDefinition, Long> {
//    List<SeatDefinition> findBySeatId(Long seatMapId);
}