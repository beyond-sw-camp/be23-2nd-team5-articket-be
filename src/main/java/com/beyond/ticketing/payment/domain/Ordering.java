package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import com.beyond.ticketing.member.domain.Member;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Builder
public class Ordering extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Member member;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    @Builder.Default
    List<OrderDetail> orderList = new ArrayList<>();
    private long amount;
    public void updateAmount(Long amount) {
        this.amount = amount;
    }

    public void updateStatus(OrderStatus orderStatus) {
        this.status = orderStatus;
    }

    public String getScheduleDate() {
        return orderList.get(0).getSeat().getSchedule().getPlayTime().toString();
    }

    public String getConcertName() {
        return orderList.get(0).getSeat().getSchedule().getConcert().getTitle();
    }

    public String getVenueName() {
        return orderList.get(0).getSeat().getSchedule().getConcert().getSeatMap().getVenue().getName();
    }

    public String getConcertUrl() {
        return orderList.get(0).getSeat().getSchedule().getConcert().getThumImgUrl();
    }

    public Long getConcertId() {
        if (orderList == null || orderList.isEmpty()) return null;
        return orderList.get(0).getSeat().getSchedule().getConcert().getId();
    }

    public Long getScheduleId() {
        // 주문 상세가 비어 있는 경우 null 반환
        if (orderList == null || orderList.isEmpty()) return null;
        // 주문에 포함된 첫 좌석의 회차 ID를 사용
        return orderList.get(0).getSeat().getSchedule().getId();
    }
}
