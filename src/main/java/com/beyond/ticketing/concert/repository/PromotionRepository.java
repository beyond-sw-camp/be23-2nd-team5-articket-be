package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    List<Promotion> findAllByOrderByDisplayOrderAsc();
}
