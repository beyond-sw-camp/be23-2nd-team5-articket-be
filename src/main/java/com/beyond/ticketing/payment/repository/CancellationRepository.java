package com.beyond.ticketing.payment.repository;
import com.beyond.ticketing.payment.domain.Cancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CancellationRepository extends JpaRepository<Cancellation,Long> {
}
