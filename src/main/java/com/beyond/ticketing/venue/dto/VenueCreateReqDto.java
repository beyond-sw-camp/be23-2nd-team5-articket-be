package com.beyond.ticketing.venue.dto;


import com.beyond.ticketing.venue.domain.Venue;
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

    public Venue toEntity(VenueStatus status) {
        return Venue.builder()
                .name(this.name)
                .venueStatus(status)
                .venueAddress(this.venueAddressReqDto.toEntity())
                .build();
    }
}
