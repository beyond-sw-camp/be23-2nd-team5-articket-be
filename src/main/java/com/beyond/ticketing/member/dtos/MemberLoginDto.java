package com.beyond.ticketing.member.dtos;

import jakarta.persistence.Column;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MemberLoginDto {
    private String email;
    @Size(min = 8, message = "비밀번호의 길이가 너무 짧습니다.")
    private String password;
}
