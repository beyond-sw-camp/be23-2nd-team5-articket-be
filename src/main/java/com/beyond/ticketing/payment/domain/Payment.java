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
    private String paymentId;

    /**
     * 실제 총 결제 금액
     * = 좌석 원금 합계 + 예매 수수료 합계
     */
    private Long amount;

    /**
     * 예매 시 부과된 총 수수료
     * 예: 좌석 2건 * 2000원 = 4000원
     */
    private Long bookingFeeAmount;



    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "Ordering_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Ordering order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Member member;
}
