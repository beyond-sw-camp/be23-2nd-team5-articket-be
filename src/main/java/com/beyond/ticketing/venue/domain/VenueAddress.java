package com.beyond.ticketing.venue.domain;

import com.beyond.ticketing.venue.dto.VenueAddressReqDto;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
@Entity
public class VenueAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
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

    public void update(VenueAddressReqDto dto){
        this.formattedAddress = dto.getFormattedAddress();
        this.road = dto.getRoad();
        this.houseNumber = dto.getHouseNumber();
        this.sido = dto.getSido();
        this.sigungu = dto.getSigungu();
        this.eupmyeondong = dto.getEupmyeondong();
        this.postCode = dto.getPostCode();
        this.addressDetail = dto.getAddressDetail();
        this.latitude = dto.getLatitude();
        this.longitude = dto.getLongitude();
    }
}