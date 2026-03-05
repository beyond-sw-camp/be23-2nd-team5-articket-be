package com.beyond.ticketing.member.dtos;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.OrganizerStatus;
import com.beyond.ticketing.member.domain.Role;
import com.beyond.ticketing.member.domain.SocialType;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MemberDetailDto {
    private Long id;
    private String name;
    private String email;
    private Role role;
    private String phoneNumber;
    private LocalDate ageVerifiedAt;
    private OrganizerStatus organizerStatus;
    private SocialType socialType;
    private LocalDateTime createdTime;
    private Long viewingCount;

    public static MemberDetailDto fromEntity(Member member) {
        return MemberDetailDto.builder().id(member.getId())
                .name(member.getName())
                .email(member.getEmail())
                .role(member.getRole())
                .phoneNumber(member.getPhoneNumber())
                .ageVerifiedAt(member.getAgeVerifiedAt())
                .organizerStatus(member.getOrganizerStatus())
                .socialType(member.getSocialType())
                .createdTime(member.getCreated_time())
                .build();
    }

}
