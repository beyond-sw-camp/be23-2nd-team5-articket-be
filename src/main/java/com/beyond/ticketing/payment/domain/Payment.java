package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.seat.domain.Seat;
import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
public class Payment extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String transactionId;
    private Long amount;
    @Builder.Default
    private PaymentStatus status = PaymentStatus.READY;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Member member;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Seat seat;
}
