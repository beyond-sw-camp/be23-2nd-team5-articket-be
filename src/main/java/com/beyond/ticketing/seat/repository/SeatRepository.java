package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {

}
