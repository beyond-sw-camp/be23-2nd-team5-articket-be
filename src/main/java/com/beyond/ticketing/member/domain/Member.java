package com.beyond.ticketing.member.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString
@Builder
public class Member extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(nullable = false, unique = true)
    private String email;
    private String password;
    @Builder.Default
    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;
    @Builder.Default
    @Enumerated(EnumType.STRING)
    private OrganizerStatus organizerStatus = OrganizerStatus.NONE;
    @Enumerated(EnumType.STRING)
    private SocialType socialType;
    private String socialId;
    private String phoneNumber;
    private LocalDate ageVerifiedAt;

    public void updateAgeVerifiedAt(String birthDate) {
        ageVerifiedAt = LocalDate.parse(birthDate);
    }

    public void updateRole(Role role) {
        this.role = role;
    }

    public void approveOrganizer() {
        this.role = Role.ORGANIZER;
        this.organizerStatus = OrganizerStatus.APPROVED;
    }

    public void rejectOrganizer() {
        this.organizerStatus = OrganizerStatus.REJECTED;
    }

    public void setPendingOrganizer() {
        this.organizerStatus = OrganizerStatus.PENDING;
    }

    public void updateInfo(String name, String phoneNumber) {
        if (name != null && !name.isEmpty()) {
            this.name = name;
        }
        if (phoneNumber != null && !phoneNumber.isEmpty()) {
            this.phoneNumber = phoneNumber;
        }
    }

    public void updateSocialType(SocialType socialType){
        this.socialType = socialType;
    }
}
