package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueAddress;
import com.beyond.ticketing.venue.domain.VenueStatus;
import com.beyond.ticketing.venue.service.VenueService;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrganizerVenueListDto {
    private Long id;
    private String name;
    private String formattedAddress;
    private String city;
    private VenueStatus status;
    private Long availableSeatMapCount; // 사용 가능 seatMap 수

    public static OrganizerVenueListDto fromEntity(Venue venue, VenueService venueService) {
        VenueAddress addr = venue.getVenueAddress();
        Long availableSeatMapCount = venueService.getAvailableSeatMapCount(venue.getId());

        return OrganizerVenueListDto.builder()
                .id(venue.getId())
                .name(venue.getName())
                .formattedAddress(addr.getFormattedAddress())
                .city(addr.getSido())
                .status(venue.getVenueStatus())
                .availableSeatMapCount(availableSeatMapCount)
                .build();
    }

}
