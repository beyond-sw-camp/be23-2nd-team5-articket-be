package com.beyond.ticketing.venue.domain;

import com.beyond.ticketing.venue.dto.VenueAddressReqDto;
import jakarta.persistence.*;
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

    // 주소 API에서 오는 고유 식별값 (카카오는 road+houseNumber 조합이 유니크)
    @Column(unique = true, nullable = false)
    private String formattedAddress; // ← unique 제약조건 추가

    private String road;
    private String houseNumber;
    private String sido;
    private String sigungu;
    private String eupmyeondong;
    private String postCode;
    private Double latitude;
    private Double longitude;

}