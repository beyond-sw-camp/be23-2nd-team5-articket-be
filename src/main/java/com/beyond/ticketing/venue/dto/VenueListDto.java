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
//공연장 목록(검색 결과)용 DTO
public class VenueListDto {
    private Long id;
    private String name;
    private VenueStatus venueStatus;
    private String formattedAddress;
    private String addressDetail;
    private long seatMapCount;

    public static VenueListDto fromEntity(Venue venue, long seatMapCount){
        return VenueListDto.builder()
                .id(venue.getId())
                .name(venue.getName())
                .venueStatus(venue.getVenueStatus())
                .formattedAddress(venue.getVenueAddress().getFormattedAddress())
                .addressDetail(venue.getAddressDetail())
                .seatMapCount(seatMapCount)
                .build();
    }
}
