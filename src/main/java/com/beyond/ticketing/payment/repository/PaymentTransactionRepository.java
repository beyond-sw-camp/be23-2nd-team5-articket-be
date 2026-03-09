package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.PaymentTransaction;
import com.beyond.ticketing.payment.domain.PaymentTransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    //특정 결제건의 이벤트를 시간순으로 조회
    List<PaymentTransaction> findByPayment_IdOrderByIdAsc(Long paymentId);

    //같은 결제 완료 이벤트가 중복 저장되지 않게 막기 위한 체크
    boolean existsByPayment_IdAndTransactionType(Long paymentId, PaymentTransactionType transactionType);

    @Query("SELECT COALESCE(SUM(pt.amount), 0) FROM PaymentTransaction pt WHERE pt.payment.id = :paymentId")
    Long sumAmountByPaymentId(@Param("paymentId") Long paymentId);
}

