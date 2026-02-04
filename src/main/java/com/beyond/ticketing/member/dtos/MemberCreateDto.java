package com.beyond.ticketing.member.dtos;

import com.beyond.ticketing.member.domain.Member;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MemberCreateDto {
    private String nickName;
    @NotBlank
    private String email;
    @NotBlank
    private String password;
    private String phone_number;
    public Member toEntity(String password) {
        return Member.builder()
                .nickName(nickName)
                .email(email)
                .password(password)
                .phoneNumber(phone_number)
                .build();
    }
}
