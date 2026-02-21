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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_address_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private VenueAddress venueAddress;
    // 상세주소는 같은 주소인 공연장마다 다를 수 있음
    private String addressDetail;

    public void updateVenue(VenueUpdateDto dto, VenueAddress newAddress){
        this.name = dto.getName();
        this.venueStatus = dto.getVenueStatus();
        this.addressDetail = dto.getAddressDetail();
        this.venueAddress = newAddress;
    }
}
