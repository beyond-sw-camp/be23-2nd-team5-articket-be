package com.beyond.ticketing.member.dtos.SNSLogin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GoogleProfileDto {//없는필드는 자동으로무시
    private String sub;
    private String email;
    private String picture;
}
