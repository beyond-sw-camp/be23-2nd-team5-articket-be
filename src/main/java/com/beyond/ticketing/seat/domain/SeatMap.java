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

    // 스테이지(무대) 정보
    @Column(nullable = false)
    @Builder.Default
    private Double stageX = 0.0;

    @Column(nullable = false)
    @Builder.Default
    private Double stageY = 0.0;

    @Column(nullable = false)
    @Builder.Default
    private Double stageWidth = 300.0;

    @Column(nullable = false)
    @Builder.Default
    private Double stageHeight = 100.0;

    @Column(nullable = false)
    @Builder.Default
    private Double stageRotation = 0.0;

    // 여러 무대(stage) 정보 - JSON 배열로 저장
    // ex: [{"x":100,"y":50,"width":300,"height":100,"rotation":0,"name":"STAGE 1"}]
    @Column(columnDefinition = "TEXT")
    private String stageListJson;

    // 배치도 썸네일 이미지 (Base64 or URL)
    @Column(columnDefinition = "LONGTEXT")
    private String thumbnailUrl;


    public void updateNameAndVersion(String name, Long version) {
        this.name = name;
        this.version = version;
    }

    public void updateStatus(SeatMapStatus status){
        this.seatMapStatus = status;
    }

    public void updateStage(Double x, Double y, Double width, Double height, Double rotation) {
        if (x != null) this.stageX = x;
        if (y != null) this.stageY = y;
        if (width != null) this.stageWidth = width;
        if (height != null) this.stageHeight = height;
        if (rotation != null) this.stageRotation = rotation;
    }

    public void updateStageList(String json) {
        this.stageListJson = json;
    }

    public void updateThumbnail(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }


    /**
     *  관리자 - 배치도 관리 - 각 배치도의 행/열, 섹션수 계산용
     */
    public int getTotalRow() {
        return sectionList.stream().mapToInt(SeatSection::getTotalRow).max().orElse(0);
    }

    public int getTotalCol() {
        return sectionList.stream().mapToInt(SeatSection::getSeatsPerRow).max().orElse(0);
    }

    public int getSectionCount() {
        return sectionList.size();
    }
}