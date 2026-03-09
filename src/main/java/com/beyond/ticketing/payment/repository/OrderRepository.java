package com.beyond.ticketing.payment.repository;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.payment.domain.OrderStatus;
import com.beyond.ticketing.payment.domain.Ordering;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Ordering, Long> {
    List<Ordering> findByMember(Member member);
    Page<Ordering> findAll(Specification<Ordering> specification, Pageable pageable);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "LEFT JOIN FETCH o.orderList od " +
            "LEFT JOIN FETCH od.seat s " +
            "LEFT JOIN FETCH s.schedule sc " +
            "LEFT JOIN FETCH sc.concert c " +
            "LEFT JOIN FETCH c.seatMap sm " +
            "LEFT JOIN FETCH sm.venue v " +
            "WHERE c.id = :concertId")
    Page<Ordering> findByConcertId(@Param("concertId") Long concertId, Pageable pageable);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "WHERE s.schedule.concert.id = :concertId")
    List<Ordering> findByConcertId(@Param("concertId") Long concertId);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "WHERE s.schedule.id = :scheduleId")
    List<Ordering> findByScheduleId(@Param("scheduleId") Long scheduleId);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "WHERE s.schedule.id = :scheduleId")
    Page<Ordering> findByScheduleId(@Param("scheduleId") Long scheduleId, Pageable pageable);

    @Query("SELECT DISTINCT o FROM Ordering o " +
            "LEFT JOIN FETCH o.orderList od " +
            "LEFT JOIN FETCH od.seat s " +
            "LEFT JOIN FETCH s.schedule sc " +
            "LEFT JOIN FETCH sc.concert c " +
            "LEFT JOIN FETCH c.seatMap sm " +
            "LEFT JOIN FETCH sm.venue v " +
            "WHERE o.id = :id")
    Optional<Ordering> findByIdWithDetail(@Param("id") Long id);

    @Query("SELECT c.category, COUNT(o) FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE o.member = :member " +
            "GROUP BY c.category")
    List<Object[]> countOrdersByCategory(@Param("member") Member member);

    Long countByMember(Member member);

    @Query("SELECT COUNT(o) FROM Ordering o " +
            "JOIN o.orderList od " +
            "JOIN od.seat s " +
            "JOIN s.schedule sc " +
            "WHERE o.member = :member AND o.status = :status " +
            "AND sc.concert.id = :concertId AND sc.playTime <= :now")
    long countByMemberAndConcertIdAndStatusAndPlayTimeBefore(
            @Param("member") Member member,
            @Param("concertId") Long concertId,
            @Param("status") OrderStatus status,
            @Param("now") LocalDateTime now
    );

    // Organizer 전체 기간 매출 합계(PAID 기준)
    @Query("SELECT COALESCE(SUM(o.amount), 0) FROM Ordering o " +
            "WHERE o.status = :status " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = o AND c.member.email = :email" +
            ")")
    Long sumAmountByOrganizerAndStatus(@Param("email") String email, @Param("status") OrderStatus status);

    // Organizer 기간 매출 합계(PAID 기준)
    @Query("SELECT COALESCE(SUM(o.amount), 0) FROM Ordering o " +
            "WHERE o.status = :status " +
            "AND o.created_time >= :from " +
            "AND o.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = o AND c.member.email = :email" +
            ")")
    Long sumAmountByOrganizerAndStatusAndCreatedBetween(
            @Param("email") String email,
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    // Organizer 기간 주문 건수(PAID 기준)
    @Query("SELECT COUNT(o) FROM Ordering o " +
            "WHERE o.status = :status " +
            "AND o.created_time >= :from " +
            "AND o.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = o AND c.member.email = :email" +
            ")")
    Long countByOrganizerAndStatusAndCreatedBetween(
            @Param("email") String email,
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    // Organizer 일자별 매출 합계(그래프용)
    @Query("SELECT FUNCTION('DATE', o.created_time), COALESCE(SUM(o.amount), 0) FROM Ordering o " +
            "WHERE o.status = :status " +
            "AND o.created_time >= :from " +
            "AND o.created_time < :to " +
            "AND EXISTS (" +
            "   SELECT 1 FROM OrderDetail od " +
            "   JOIN od.seat s " +
            "   JOIN s.schedule sc " +
            "   JOIN sc.concert c " +
            "   WHERE od.order = o AND c.member.email = :email" +
            ") " +
            "GROUP BY FUNCTION('DATE', o.created_time) " +
            "ORDER BY FUNCTION('DATE', o.created_time) ASC")
    List<Object[]> findDailySalesByOrganizer(
            @Param("email") String email,
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
}
