package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.Ordering;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Ordering,Long> {
}
