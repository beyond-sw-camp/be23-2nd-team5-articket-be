package com.beyond.ticketing.venue.domain;

import com.beyond.ticketing.venue.dto.VenueUpdateDto;
import jakarta.persistence.*;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
@Entity
public class Venue {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Enumerated(EnumType.STRING)
    private VenueStatus venueStatus;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "venue_address_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private VenueAddress venueAddress;

    public void updateVenue(VenueUpdateDto dto){
        this.name = dto.getName();
        this.venueStatus = dto.getVenueStatus();
        this.venueAddress.update(dto.getVenueAddressReqDto());
    }
}
