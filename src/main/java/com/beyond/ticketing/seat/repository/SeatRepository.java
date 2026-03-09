package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByScheduleId(Long scheduleId);

    boolean existsBySeatDefinitionId(Long seatDefinitionId);

    @Query("SELECT COUNT(s) > 0 FROM Seat s WHERE s.seatDefinition.id IN :definitionIds")
    boolean existsByDefinitionIds(@Param("definitionIds") List<Long> definitionIds);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END " +
            "FROM Seat s " +
            "WHERE s.seatDefinition.seatSection.id = :sectionId")
    boolean existsBySeatSectionId(@Param("sectionId") Long sectionId);

    @Query("SELECT s FROM Seat s " +
            "JOIN FETCH s.seatDefinition sd " +
            "JOIN FETCH sd.seatSection " +
            "WHERE s.schedule.id = :scheduleId")
    List<Seat> findByScheduleIdWithDetails(@Param("scheduleId") Long scheduleId);

    @Query("SELECT s FROM Seat s WHERE s.seatDefinition.seatSection.id = :seatSectionId")
    List<Seat> findBySeatSectionId(@Param("seatSectionId") Long seatSectionId);

    boolean existsByScheduleIdAndSeatStatus(Long scheduleId, SeatStatus seatStatus);

    Long countByScheduleId(Long scheduleId);

    Long countByScheduleIdAndSeatStatus(Long scheduleId, SeatStatus seatStatus);

    @Query("SELECT DISTINCT s.seatDefinition.gradeDefault, s.price FROM Seat s WHERE s.schedule.id = :scheduleId")
    List<Object[]> findGradePricesByScheduleId(@Param("scheduleId") Long scheduleId);

    @Query("SELECT s.seatDefinition.gradeDefault, COUNT(s) FROM Seat s " +
            "WHERE s.schedule.id = :scheduleId AND s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.AVAILABLE " +
            "GROUP BY s.seatDefinition.gradeDefault")
    List<Object[]> countAvailableSeatsByGrade(@Param("scheduleId") Long scheduleId);

    //=========================== 전체 공연 기준 별 ================================
    
    /**
     * 주최자 기준 구역별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT ss.name, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN sd.seatSection ss " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "GROUP BY ss.name " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findSectionSalesSummaryByOrganizer(@Param("email") String email);

    /**
     * 주최자 기준 등급별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT sd.gradeDefault, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "GROUP BY sd.gradeDefault " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findGradeSalesSummaryByOrganizer(@Param("email") String email);

    /**
     * 주최자 공연 전체 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email")
    Long countAllSeatsByOrganizer(@Param("email") String email);

    /**
     * 주최자 공연 전체 좌석 중 특정 상태 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND s.seatStatus = :seatStatus")
    Long countSeatsByOrganizerAndStatus(@Param("email") String email, @Param("seatStatus") SeatStatus seatStatus);

    //=========================== 특정 공연 기준별 ================================

    /**
     * 특정 공연 기준 구역별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT ss.name, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN sd.seatSection ss " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND c.id = :concertId " +
            "GROUP BY ss.name " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findSectionSalesSummaryByConcertIdAndOrganizer(
            @Param("email") String email,
            @Param("concertId") Long concertId
    );

    /**
     * 특정 공연 기준 등급별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT sd.gradeDefault, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND c.id = :concertId " +
            "GROUP BY sd.gradeDefault " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findGradeSalesSummaryByConcertIdAndOrganizer(
            @Param("email") String email,
            @Param("concertId") Long concertId
    );

    /**
     * 특정 공연 기준 전체 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND c.id = :concertId")
    Long countAllSeatsByConcertIdAndOrganizer(
            @Param("email") String email,
            @Param("concertId") Long concertId
    );

    /**
     * 특정 공연 기준 상태별 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND c.id = :concertId " +
            "AND s.seatStatus = :seatStatus")
    Long countSeatsByConcertIdAndOrganizerAndStatus(
            @Param("email") String email,
            @Param("concertId") Long concertId,
            @Param("seatStatus") SeatStatus seatStatus
    );

    //=========================== 특정 회차 기준별 ================================

    /**
     * 특정 회차 기준 구역별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT ss.name, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN sd.seatSection ss " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.id = :scheduleId " +
            "GROUP BY ss.name " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findSectionSalesSummaryByScheduleIdAndOrganizer(
            @Param("email") String email,
            @Param("scheduleId") Long scheduleId
    );

    /**
     * 특정 회차 기준 등급별 전체 좌석 수 / 판매 좌석 수 집계
     */
    @Query("SELECT sd.gradeDefault, COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.seatDefinition sd " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.id = :scheduleId " +
            "GROUP BY sd.gradeDefault " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN 1 ELSE 0 END) DESC")
    List<Object[]> findGradeSalesSummaryByScheduleIdAndOrganizer(
            @Param("email") String email,
            @Param("scheduleId") Long scheduleId
    );

    /**
     * 특정 회차 기준 전체 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.id = :scheduleId")
    Long countAllSeatsByScheduleIdAndOrganizer(
            @Param("email") String email,
            @Param("scheduleId") Long scheduleId
    );

    /**
     * 특정 회차 기준 상태별 좌석 수
     */
    @Query("SELECT COUNT(s) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.id = :scheduleId " +
            "AND s.seatStatus = :seatStatus")
    Long countSeatsByScheduleIdAndOrganizerAndStatus(
            @Param("email") String email,
            @Param("scheduleId") Long scheduleId,
            @Param("seatStatus") SeatStatus seatStatus
    );
}
