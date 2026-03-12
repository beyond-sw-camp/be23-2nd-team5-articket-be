package com.beyond.ticketing.concert.domain;

import com.beyond.ticketing.performer.domain.Performer;
import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @ToString(exclude = {"concert", "performer"})
@Builder
public class ConcertPerformer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "concert_id", nullable = false)
    private Concert concert;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "performer_id", nullable = false)
    private Performer performer;

    private String roleName; // 예: 주연, 조연, 특별출연 등 (선택적)

    public void updateRoleName(String roleName) {
        this.roleName = roleName;
    }
}
