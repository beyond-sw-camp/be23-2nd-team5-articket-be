package com.beyond.ticketing.member.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;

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
    private String nickName;
    @Column(nullable = false, unique = true)
    private String email;
    private String password;
    @Builder.Default
    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;
    @Enumerated(EnumType.STRING)
    private SocialType socialType;
    private String socialId;
    private String phoneNumber;
    private LocalDateTime ageVerifiedAt;

}
