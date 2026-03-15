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
    public static final String DEL_YN_NO = "N";
    public static final String DEL_YN_YES = "Y";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @Column(unique = true)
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
    @Builder.Default
    @Column(nullable = false, length = 1)
    private String delYn = DEL_YN_NO;

    // 본인인증 결과로 받은 이름, 생년월일, 전화번호를 반영
    public void updateVerifiedProfile(String name, String birthDate, String phoneNumber) {
        this.ageVerifiedAt = LocalDate.parse(birthDate);
        if (name != null && !name.isEmpty()) {
            this.name = name;
        }
        if (phoneNumber != null && !phoneNumber.isEmpty()) {
            this.phoneNumber = phoneNumber;
        }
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

    // 기존 이름 또는 번호를 변경한다면 다시 본인인증하도록 null 처리
    public void updateInfo(String name, String phoneNumber) {
        boolean changed = false;

        if (name != null && !name.isEmpty() && !name.equals(this.name)) {
            this.name = name;
            changed = true;
        }

        if (phoneNumber != null && !phoneNumber.isEmpty() && !phoneNumber.equals(this.phoneNumber)) {
            this.phoneNumber = phoneNumber;
            changed = true;
        }

        if (changed) {
            this.ageVerifiedAt = null;
        }
    }

    public void updateSocialType(SocialType socialType){
        this.socialType = socialType;
    }
    // 탈퇴후 재가입 허용하기 위한 eamil값 null 처리
    public void softDelete() {
        this.delYn = DEL_YN_YES;
        this.email = null;
        this.socialId = null;
    }
}
