package com.beyond.ticketing.venue.dto;


import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueAddress;
import com.beyond.ticketing.venue.domain.VenueStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//관리자 공연장 등록용 DTO
public class VenueCreateReqDto {
    @NotBlank
    private String name;
    //주소 API 결과를 그대로 담아서 전달
    private VenueAddressReqDto venueAddressReqDto;
    private String addressDetail;

    public Venue toEntity(VenueStatus status, VenueAddress venueAddress) {
        return Venue.builder()
                .name(this.name)
                .venueStatus(status)
                // Service에서 findAddressOrCreateAddress()로 확인한 주소 주입
                .venueAddress(venueAddress)
                .addressDetail(this.addressDetail)
                .build();
    }
}
