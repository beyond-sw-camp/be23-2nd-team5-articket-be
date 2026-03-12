package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "payment_transaction")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString(exclude = "payment")
@Builder
// 한 결제건에 대해 발생한 금액 이벤트를 누적 저장하는 엔티티
public class PaymentTransaction extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT), nullable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private PaymentTransactionType transactionType;

    @Column(nullable = false)
    private Long amount;

    @Column(length = 200)
    private String pgTransactionId;

    @Column(length = 500)
    private String reason;
}

