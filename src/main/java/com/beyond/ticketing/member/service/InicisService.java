package com.beyond.ticketing.member.service;

import com.beyond.ticketing.member.dtos.Inicis.InicisResDto;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.dtos.SNSLogin.AccessTokenDto;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Service
public class InicisService {
    @Value("${portone.secret}")
    String portoneApiSecret;
    public ProfileDto getProfile(String identityVerificationId){
        RestClient restClient = RestClient.create();
        System.out.println(identityVerificationId);
        MultiValueMap<String,String> params = new LinkedMultiValueMap<>();
        //서버 투 서버 get요청 보내기
        String url = "https://api.portone.io/identity-verifications/" + identityVerificationId;
        ResponseEntity<ProfileDto> response = restClient.get()
                .uri(url)
                .header("Authorization", "PortOne " + portoneApiSecret)
                .retrieve()
                .toEntity(ProfileDto.class);
        System.out.println(response.getBody());
        return response.getBody();
    }


//
//        System.out.println(impUid);
//        RestClient restClient = RestClient.create();
//        String impKey = "본인키";
//        String impSecret = "본인시크릿코드";
//        String strUrl = "https://api.iamport.kr/users/getToken"; // 토큰 요청 보낼 주소
//        String access_token = " ";
//        String phone = "";
//        String name = "";
//        String birthDate = "";
//
//        String verificationId = request.getIdentityVerificationId();
//        String url = "https://api.portone.io/identity-verifications/" + verificationId;
//
//        // 헤더 설정
//        HttpHeaders headers = new HttpHeaders();
//        headers.set("Authorization", "PortOne " + portoneApiSecret);
//        HttpEntity<String> entity = new HttpEntity<>(headers);
//
//        // API 호출
//        ResponseEntity<PortOneResponse> response = restTemplate.exchange(
//                url,
//                HttpMethod.GET,
//                entity,
//                PortOneResponse.class
//        );
//
//        PortOneResponse verification = response.getBody();
//
//        if (verification == null || !"VERIFIED".equals(verification.getStatus())) {
//            // 인증 실패 처리
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("인증에 실패하였습니다.");
//        }
//
//        // 인증 성공 로직
//        return ResponseEntity.ok(verification);
//    }

}
