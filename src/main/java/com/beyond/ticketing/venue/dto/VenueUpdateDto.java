package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.VenueStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class VenueUpdateDto {
    private String name;
    private VenueStatus venueStatus;
    private VenueAddressReqDto venueAddressReqDto;
    private String addressDetail;
}
