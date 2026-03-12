package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.performer.domain.Performer;
import com.beyond.ticketing.seat.domain.Seat;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString(exclude = {"order", "member", "transactions"})
@Builder
public class Payment extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String paymentId;

    /**
     * 실제 총 결제 금액
     * 좌석 원금 합계 + 예매 수수료 합계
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
    
    /**
     * 환불/취소 완료 시각 조회용.
     * 성능 주의:
     * 목록 화면에서 lazy N+1이 커지면 fetch join 기반 전용 조회로 분리
     * 일단 페이지 크기 20 기준이면 시작점으로는 감당 가능한 수준
     */
    @OneToMany(mappedBy = "payment", fetch = FetchType.LAZY)
    @Builder.Default
    private List<PaymentTransaction> transactions = new ArrayList<>();
}
