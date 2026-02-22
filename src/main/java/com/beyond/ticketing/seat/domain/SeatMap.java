package com.beyond.ticketing.seat.domain;

import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapUpdateDto;
import com.beyond.ticketing.venue.domain.Venue;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
@Entity
// 복합 유니크 제약조건(세 컬럼의 조합이 유일 조건)
@Table(
        name = "seat_map",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_seatmap_venue_name_version",
                        columnNames = {"venue_id", "name", "version"}
                )
        }
)
public class SeatMap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long version;

    @Enumerated(EnumType.STRING)
    private SeatMapStatus seatMapStatus;

    // 배치도 이름 추가(관리자가 배치도 생성후 공연 주최자가 배치도 선택할때 구분 필요)
    // 콘서트형, VIP확장형 등
    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "venue_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Venue venue;

    @OneToMany(mappedBy = "seatMap", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SeatSection> sectionList = new ArrayList<>();

    public void addSection(SeatSection section) {
        sectionList.add(section);
    }

    public void updateName(SeatMapUpdateDto dto){
        this.name = dto.getName();
    }

    public void updateStatus(SeatMapStatus status){
        this.seatMapStatus = status;
    }
}