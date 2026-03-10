package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.payment.domain.PaymentTransaction;
import com.beyond.ticketing.payment.domain.PaymentTransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;


@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    //같은 결제 완료 이벤트가 중복 저장되지 않게 막기 위한 체크
    boolean existsByPayment_IdAndTransactionType(Long paymentId, PaymentTransactionType transactionType);

    /**
     * 주최자 전체 순매출 합계
     */
    @Query("SELECT COALESCE(SUM(pt.amount), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email" +
            ")")
    Long sumNetSalesByOrganizer(@Param("email") String email);

    /**
     * 주최자 기간 순매출 합계
     */
    @Query("SELECT COALESCE(SUM(pt.amount), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE pt.created_time >= :from " +
            "AND pt.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email" +
            ")")
    Long sumNetSalesByOrganizerAndCreatedBetween(
            @Param("email") String email,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    /**
     * 최근 7일 일별 순매출
     */
    @Query("SELECT FUNCTION('DATE', pt.created_time), COALESCE(SUM(pt.amount), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE pt.created_time >= :from " +
            "AND pt.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email" +
            ") " +
            "GROUP BY FUNCTION('DATE', pt.created_time) " +
            "ORDER BY FUNCTION('DATE', pt.created_time) ASC")
    List<Object[]> findDailyNetSalesByOrganizer(
            @Param("email") String email,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    /**
     * 회차별 순매출 TOP N
     */
    @Query("SELECT sc.id, c.id, c.title, c.status, sc.playTime, sc.status, COALESCE(SUM(pt.amount), 0) " +
            "FROM PaymentTransaction pt " +
            "JOIN pt.payment p " +
            "JOIN p.order o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND od.id = (" +
            "   SELECT MIN(od2.id) FROM OrderDetail od2 WHERE od2.order = o" +
            ") " +
            "GROUP BY sc.id, c.id, c.title, c.status, sc.playTime, sc.status " +
            "ORDER BY COALESCE(SUM(pt.amount), 0) DESC")
    List<Object[]> findTopScheduleNetSalesByOrganizer(@Param("email") String email, Pageable pageable);

    // 정산/리포트 화면, 공연/회차 선택 필터가 적용된 일별 매출/환불 차트 집계
    @Query("SELECT FUNCTION('DATE', pt.created_time), " +
            "COALESCE(SUM(CASE WHEN pt.amount > 0 THEN pt.amount ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN pt.amount < 0 THEN -pt.amount ELSE 0 END), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE pt.created_time >= :from " +
            "AND pt.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email " +
            "   AND (:concertId IS NULL OR c.id = :concertId) " +
            "   AND (:scheduleId IS NULL OR sc.id = :scheduleId)" +
            ") " +
            "GROUP BY FUNCTION('DATE', pt.created_time) " +
            "ORDER BY FUNCTION('DATE', pt.created_time) ASC")
    List<Object[]> findDailySalesRefundSummaryByScope(
            @Param("email") String email,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("concertId") Long concertId,
            @Param("scheduleId") Long scheduleId
    );

    // 선택한 공연/회차 범위의 이번 달 환불 요약 카드 집계
    @Query("SELECT " +
            "COALESCE(SUM(CASE WHEN pt.amount < 0 THEN -pt.amount ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN pt.amount < 0 THEN 1 ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN pt.amount > 0 THEN pt.amount ELSE 0 END), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE pt.created_time >= :from " +
            "AND pt.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email " +
            "   AND (:concertId IS NULL OR c.id = :concertId) " +
            "   AND (:scheduleId IS NULL OR sc.id = :scheduleId)" +
            ")")
    Object[] findRefundSummaryByScopeAndCreatedBetween(
            @Param("email") String email,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("concertId") Long concertId,
            @Param("scheduleId") Long scheduleId
    );

    @Query("SELECT " +
            "COALESCE(SUM(CASE WHEN pt.amount < 0 THEN -pt.amount ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN pt.amount < 0 THEN 1 ELSE 0 END), 0), " +
            "COALESCE(SUM(CASE WHEN pt.amount > 0 THEN pt.amount ELSE 0 END), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email " +
            "   AND (:concertId IS NULL OR c.id = :concertId) " +
            "   AND (:scheduleId IS NULL OR sc.id = :scheduleId)" +
            ")")
    Object[] findRefundSummaryByScope(
            @Param("email") String email,
            @Param("concertId") Long concertId,
            @Param("scheduleId") Long scheduleId
    );

    // 선택한 공연/회차 범위의 월별 순매출 정산 테이블 집계
    @Query("SELECT FUNCTION('DATE_FORMAT', pt.created_time, '%Y-%m'), COALESCE(SUM(pt.amount), 0) " +
            "FROM PaymentTransaction pt " +
            "WHERE EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = pt.payment.order " +
            "   AND c.member.email = :email " +
            "   AND (:concertId IS NULL OR c.id = :concertId) " +
            "   AND (:scheduleId IS NULL OR sc.id = :scheduleId)" +
            ") " +
            "GROUP BY FUNCTION('DATE_FORMAT', pt.created_time, '%Y-%m') " +
            "ORDER BY FUNCTION('DATE_FORMAT', pt.created_time, '%Y-%m') DESC")
    List<Object[]> findMonthlyNetSalesByScope(
            @Param("email") String email,
            @Param("concertId") Long concertId,
            @Param("scheduleId") Long scheduleId
    );
}

