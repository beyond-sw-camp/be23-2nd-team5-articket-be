package com.beyond.ticketing.member.dtos.Inicis;

import com.beyond.ticketing.member.dtos.SNSLogin.KakaoProfileDto;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProfileDto {
    private VerifiedCustomer verifiedCustomer;
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class VerifiedCustomer{
        private String name;
        private String birthDate;
        private String phoneNumber;
        private String gender;
    }
}
