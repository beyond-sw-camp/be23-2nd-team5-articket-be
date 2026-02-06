package com.beyond.ticketing.member.dtos.SNSLogin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class KakaoProfileDto {//없는필드는 자동으로무시
    private String id;
    private KakaoAccount kakao_account;
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class KakaoAccount{
        private String email;
        private Profile profile;
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Profile{
        private String nickname;
        private String thumbnail_image_url;
    }
}
