package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import com.beyond.ticketing.member.domain.Member;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
public class Ordering extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Member member;

    //주문 멱등성 보장용 uuid
    @Builder.Default
    private String uuid = UUID.randomUUID().toString();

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
}
