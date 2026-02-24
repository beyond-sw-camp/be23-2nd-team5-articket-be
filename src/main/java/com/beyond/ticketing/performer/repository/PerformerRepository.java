package com.beyond.ticketing.performer.repository;

import com.beyond.ticketing.performer.domain.Performer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PerformerRepository extends JpaRepository<Performer, Long> {
    Page<Performer> findByNameContaining(String name, Pageable pageable);
}
