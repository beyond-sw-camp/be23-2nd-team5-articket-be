package com.beyond.ticketing.seat.domain;

import com.beyond.ticketing.seat.dto.SeatMapUpdateDto;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueAddress;
import jakarta.persistence.*;
import lombok.*;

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
    private int version;

    @Enumerated(EnumType.STRING)
    private SeatMapStatus seatMapStatus;

    // 배치도 이름 추가(관리자가 배치도 생성후 공연 주최자가 배치도 선택할때 구분 필요)
    // 콘서트형, VIP확장형 등
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private int rowCount;
    @Column(nullable = false)
    private int colCount;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "venue_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Venue venue;

    public void updateName(SeatMapUpdateDto dto){
        this.name = dto.getName();
    }

    public void updateStatus(SeatMapStatus status){
        this.seatMapStatus = status;
    }
}