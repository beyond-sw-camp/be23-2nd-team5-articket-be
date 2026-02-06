package com.beyond.ticketing.member.service;

import com.beyond.ticketing.member.dtos.SNSLogin.AccessTokenDto;
import com.beyond.ticketing.member.dtos.SNSLogin.GoogleProfileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
public class GoogleService {
    @Value("${oauth.google.client-id}")
    private String googleClientId;
    @Value("${oauth.google.client-secret}")
    private String googleClientSecret;
    @Value("${oauth.google.redirect-uri}")
    private String googleRedirectUri;
    public AccessTokenDto getAccessToken(String code) {
//        인가코드, clientId, client_secret, redirect_uri, grant_type
        RestClient restClient = RestClient.create();
//        MultiValueMap을 통해 자동으로 form-data형식으로 body조립가능
        MultiValueMap<String,String> params = new LinkedMultiValueMap<>();
        params.add("code", code);
        params.add("client_id", googleClientId);
        params.add("client_secret", googleClientSecret);
        params.add("redirect_uri", googleRedirectUri);
        params.add("grant_type", "authorization_code");
        ResponseEntity<AccessTokenDto> response = restClient.post()
                .uri("https://oauth2.googleapis.com/token")//tokenuri
                .header("Content-Type", "application/x-www-form-urlencoded")
                .body(params)
//                retrieve: 응답 body값만을 추출
                .retrieve()
                .toEntity(AccessTokenDto.class);
        System.out.println("응답 accesstoken JSON" + response.getBody());
        return response.getBody();
    }
    public GoogleProfileDto getGoogleProfile(String accessToken){
        //        인가코드, clientId, client_secret, redirect_uri, grant_type
        RestClient restClient = RestClient.create();
        ResponseEntity<GoogleProfileDto> response = restClient.get()
                .uri("https://openidconnect.googleapis.com/v1/userinfo")//tokenuri
                .header("Authorization", "Bearer" + accessToken)
                .retrieve()
                .toEntity(GoogleProfileDto.class);
        System.out.println("profile JSON" + response.getBody());
        return response.getBody();
    }
}
