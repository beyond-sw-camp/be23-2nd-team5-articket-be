package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueAddress;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VenueNearbyResDto {
    private Long id;
    private String name;
    private String formattedAddress;
    private Double latitude;
    private Double longitude;
    private Double distanceKm; // 현재 위치로부터의 거리

    public static VenueNearbyResDto from(Venue venue, Double distanceKm) {
        VenueAddress addr = venue.getVenueAddress();
        return VenueNearbyResDto.builder()
                .id(venue.getId())
                .name(venue.getName())
                .formattedAddress(addr != null ? addr.getFormattedAddress() : null)
                .latitude(addr != null ? addr.getLatitude() : null)
                .longitude(addr != null ? addr.getLongitude() : null)
                .distanceKm(distanceKm != null
                    ? Math.round(distanceKm * 100.0) / 100.0  // 소수점 2자리
                    : null)
                .build();
    }
}