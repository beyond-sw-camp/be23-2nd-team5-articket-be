package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByPaymentId(String paymentId);
    Optional<Payment> findByOrder(Ordering order);
}
