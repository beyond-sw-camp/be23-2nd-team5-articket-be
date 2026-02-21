package com.beyond.ticketing.venue.dto;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class VenueDetailDto {
    private Long id;
    private String name;
    private VenueStatus venueStatus;
    private String addressDetail;

    // 주소 전체
    private String formattedAddress;
    private String road;
    private String houseNumber;
    private String sido;
    private String sigungu;
    private String eupmyeondong;
    private String postCode;
    private Double latitude;
    private Double longitude;

    // (이미지 확장 예정)
    //private List<VenueImageResDto> images;

    // (좌석수 확장 예정)
    // private int seatCount;

    public static VenueDetailDto fromEntity(Venue venue) {
        // 자바 10이상부터 가능 문법 (메서드 내부의 지역 변수에서 사용 가능)
        // VenueAddress addr = venue.getVenueAddress(); 와 같음
        var addr = venue.getVenueAddress();

        return VenueDetailDto.builder()
                .id(venue.getId())
                .name(venue.getName())
                .venueStatus(venue.getVenueStatus())
                .formattedAddress(addr.getFormattedAddress())
                .road(addr.getRoad())
                .houseNumber(addr.getHouseNumber())
                .sido(addr.getSido())
                .sigungu(addr.getSigungu())
                .eupmyeondong(addr.getEupmyeondong())
                .postCode(addr.getPostCode())
                .addressDetail(venue.getAddressDetail())
                .latitude(addr.getLatitude())
                .longitude(addr.getLongitude())
                .build();
    }
}