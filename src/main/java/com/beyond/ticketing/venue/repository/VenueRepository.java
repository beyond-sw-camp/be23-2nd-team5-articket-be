package com.beyond.ticketing.venue.repository;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueStatus;
import com.beyond.ticketing.venue.dto.OrganizerVenueListDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VenueRepository extends JpaRepository<Venue, Long> {

    // 공연장 이름, 상세주소, 공통주소로 공연장 존재 여부 체크
    boolean existsByNameAndAddressDetailAndVenueAddress_FormattedAddress(
            String name,
            String addressDetail,
            String formattedAddress
    );
    
    Page<Venue> findAll(Specification<Venue> specification, Pageable pageable);

    @Query("SELECT v FROM Venue v WHERE (:status IS NULL OR v.venueStatus = :status)")
    Page<Venue> findAllForVenues(@Param("status") VenueStatus status, Pageable pageable);
}
