package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//공연장 등록 결과 응답 DTO
public class VenueCreateResDto {
    private Long venueId;
    private String name;
    private VenueStatus venueStatus;
    private String formattedAddress;
    private String addressDetail;

    public static VenueCreateResDto fromEntity(Venue venue) {
        return VenueCreateResDto.builder()
                .venueId(venue.getId())
                .name(venue.getName())
                .venueStatus(venue.getVenueStatus())
                .formattedAddress(venue.getVenueAddress().getFormattedAddress())
                .addressDetail(venue.getAddressDetail())
                .build();
    }
}
