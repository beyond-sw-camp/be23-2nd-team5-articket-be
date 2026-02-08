package com.beyond.ticketing.member.service;

import com.beyond.ticketing.member.dtos.SNSLogin.AccessTokenDto;
import com.beyond.ticketing.member.dtos.SNSLogin.KakaoProfileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
public class KakaoService {
    @Value("${oauth.kakao.client-id}")
    private String kakaoClientId;
    @Value("${oauth.kakao.redirect-uri}")
    private String kakaoRedirectUri;
    public AccessTokenDto getAccessToken(String code) {
//        인가코드, clientId, client_secret, redirect_uri, grant_type
        RestClient restClient = RestClient.create();
//        MultiValueMap을 통해 자동으로 form-data형식으로 body조립가능
        MultiValueMap<String,String> params = new LinkedMultiValueMap<>();
        params.add("code", code);
        params.add("client_id", kakaoClientId);
        params.add("redirect_uri", kakaoRedirectUri);
        params.add("grant_type", "authorization_code");
        //서버 투 서버 post요청 보내기
        ResponseEntity<AccessTokenDto> response = restClient.post()
                .uri("https://kauth.kakao.com/oauth/token")//tokenuri
                .header("Content-Type", "application/x-www-form-urlencoded")
                .body(params)
//                retrieve: 응답 body값만을 추출
                .retrieve()
                .toEntity(AccessTokenDto.class);
        System.out.println("응답 accesstoken JSON" + response.getBody());
        return response.getBody();
    }
    public KakaoProfileDto getKakaoProfile(String accessToken){
        //        인가코드, clientId, client_secret, redirect_uri, grant_type
        RestClient restClient = RestClient.create();
        ResponseEntity<KakaoProfileDto> response = restClient.get()
                .uri("https://kapi.kakao.com/v2/user/me")//tokenuri
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .toEntity(KakaoProfileDto.class);
        System.out.println("profile JSON" + response.getBody());
        return response.getBody();
    }
}
