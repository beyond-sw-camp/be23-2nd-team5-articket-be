package com.beyond.ticketing.member.dtos;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.OrganizerStatus;
import com.beyond.ticketing.member.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MemberCreateDto {
    private String name;
    @NotBlank
    private String email;
    @NotBlank
    private String password;

    @Pattern(regexp = "^010-\\d{4}-\\d{4}$", message = "전화번호는 010-xxxx-xxxx 형식이어야 합니다.")
    private String phoneNumber;
    private Role role; // USER or ORGANIZER

    public Member toEntity(String encodedPassword) {
        Role initialRole = Role.USER; // Always USER initially for both USER and ORGANIZER applicants
        OrganizerStatus initialStatus = OrganizerStatus.NONE;

        if (this.role == Role.ORGANIZER) {
            initialStatus = OrganizerStatus.PENDING;
        }

        return Member.builder()
                .name(name)
                .email(email)
                .password(encodedPassword)
                .phoneNumber(phoneNumber)
                .role(initialRole)
                .organizerStatus(initialStatus)
                .build();
    }
}
