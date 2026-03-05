package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import org.springframework.data.domain.Pageable;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    /**
     * 특정 회차의 모든 좌석 조회 (판매 현황 집계용)
     */
    List<Seat> findByScheduleId(Long scheduleId);

    /**
     * 특정 좌석 정의가 실제 판매 좌석에서 사용되는지 확인
     */
    boolean existsBySeatDefinitionId(Long seatDefinitionId);

    /**
     * 판매된 좌석이 하나라도 있는지 여부
     */
    @Query("SELECT COUNT(s) > 0 FROM Seat s WHERE s.seatDefinition.id IN :definitionIds")
    boolean existsByDefinitionIds(@Param("definitionIds") List<Long> definitionIds);

    /**
     * 섹션에 속한 좌석 정의들 중 하나라도 사용 중인지 확인
     */
    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END " +
            "FROM Seat s " +
            "WHERE s.seatDefinition.seatSection.id = :sectionId")
    boolean existsBySeatSectionId(@Param("sectionId") Long sectionId);

    /**
     * N+1 문제 방지: Seat을 조회할 때 연관된 SeatDefinition과 SeatSection을 한 번의 쿼리로 다 가져오기
     */
    @Query("SELECT s FROM Seat s " +
            "JOIN FETCH s.seatDefinition sd " +
            "JOIN FETCH sd.seatSection " +
            "WHERE s.schedule.id = :scheduleId")
    List<Seat> findByScheduleIdWithDetails(@Param("scheduleId") Long scheduleId);


    @Query("SELECT s FROM Seat s WHERE s.seatDefinition.seatSection.id = :seatSectionId")
    List<Seat> findBySeatSectionId(@Param("seatSectionId") Long seatSectionId);

    // 회차별 판매/예약 좌석 확인
    boolean existsByScheduleIdAndSeatStatus(Long scheduleId, com.beyond.ticketing.seat.domain.SeatStatus seatStatus);

    // 회차별 좌석 수 집계
    Long countByScheduleId(Long scheduleId);
    Long countByScheduleIdAndSeatStatus(Long scheduleId, com.beyond.ticketing.seat.domain.SeatStatus seatStatus);

    // 회차별 등급별 가격 조회 (Distinct)
    @Query("SELECT DISTINCT s.seatDefinition.gradeDefault, s.price FROM Seat s WHERE s.schedule.id = :scheduleId")
    List<Object[]> findGradePricesByScheduleId(@Param("scheduleId") Long scheduleId);

    // 회차별 등급별 잔여석 조회
    @Query("SELECT s.seatDefinition.gradeDefault, COUNT(s) FROM Seat s " +
            "WHERE s.schedule.id = :scheduleId AND s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.AVAILABLE " +
            "GROUP BY s.seatDefinition.gradeDefault")
    List<Object[]> countAvailableSeatsByGrade(@Param("scheduleId") Long scheduleId);

    // Organizer 공연별 매출/잔여좌석 요약 (매출 기준 내림차순, Pageable로 TOP N 조회)
    @Query("SELECT c.id, c.title, c.status, " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN s.price ELSE 0 END), " +
            "COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.AVAILABLE THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "GROUP BY c.id, c.title, c.status " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN s.price ELSE 0 END) DESC")
    List<Object[]> findConcertSalesSummaryByOrganizer(@Param("email") String email, Pageable pageable);
}

