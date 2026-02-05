package com.beyond.ticketing.member.dtos.SNSLogin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)//없는 필드는 자동무시
public class AccessTokenDto {
    private String access_token;//변수명이 정해져있음
    private String expires_in;
    private String scope;
    private String id_token;
}
