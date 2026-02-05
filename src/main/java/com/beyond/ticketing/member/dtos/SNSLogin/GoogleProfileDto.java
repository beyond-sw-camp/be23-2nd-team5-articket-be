package com.beyond.ticketing.member.dtos.SNSLogin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GoogleProfileDto {
    private String sub;
    private String email;
}
