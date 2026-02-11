package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.VenueAddress;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//공연장 주소입력값 등록용 DTO
public class VenueAddressReqDto {
    private String formattedAddress;
    private String road;
    private String houseNumber;
    private String sido;
    private String sigungu;
    private String eupmyeondong;
    private String postCode;
    private String addressDetail;
    private Double latitude;
    private Double longitude;

    public VenueAddress toEntity() {
        return VenueAddress.builder()
                .formattedAddress(this.formattedAddress)
                .addressDetail(this.addressDetail)
                .sido(this.sido)
                .sigungu(this.sigungu)
                .eupmyeondong(this.eupmyeondong)
                .road(this.road)
                .houseNumber(this.houseNumber)
                .postCode(this.postCode)
                .latitude(this.latitude)
                .longitude(this.longitude)
                .build();
    }
}
