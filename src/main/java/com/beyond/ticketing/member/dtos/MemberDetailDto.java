package com.beyond.ticketing.member.dtos;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.domain.SocialType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MemberDetailDto {
    private Long id;
    private String nickName;
    private String email;
    private Role role;
    private String phoneNumber;
    private LocalDateTime ageVerifiedAt;

    public static MemberDetailDto fromEntity(Member member) {
        return MemberDetailDto.builder().id(member.getId())
                .nickName(member.getNickName())
                .email(member.getEmail())
                .role(member.getRole())
                .phoneNumber(member.getPhoneNumber())
                .ageVerifiedAt(member.getAgeVerifiedAt()).build();
    }

}
