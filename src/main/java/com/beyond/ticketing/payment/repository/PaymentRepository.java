package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
}
