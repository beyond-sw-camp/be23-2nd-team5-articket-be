package com.beyond.ticketing.venue.repository;

import com.beyond.ticketing.venue.domain.Venue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, Long> {
    Page<Venue> findAll(Specification<Venue> specification, Pageable pageable);
}
