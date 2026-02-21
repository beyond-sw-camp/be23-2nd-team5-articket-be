package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.Ordering;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Ordering,Long> {
    Optional<Ordering> findByUuid(String uuid);
}
