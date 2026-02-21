package com.beyond.ticketing.venue.repository;

import com.beyond.ticketing.venue.domain.VenueAddress;
import com.beyond.ticketing.venue.dto.VenueAddressReqDto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VenueAddressRepositoy extends JpaRepository<VenueAddress, Long> {

    Optional<VenueAddress> findByFormattedAddress(String formattedAddress);
}
