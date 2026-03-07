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

    // Organizer schedule-level sales and remaining seats summary (Top N by revenue).
    @Query("SELECT sc.id, c.id, c.title, c.status, sc.playTime, sc.status, " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN s.price ELSE 0 END), " +
            "COUNT(s), " +
            "SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.AVAILABLE THEN 1 ELSE 0 END) " +
            "FROM Seat s " +
            "JOIN s.schedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "GROUP BY sc.id, c.id, c.title, c.status, sc.playTime, sc.status " +
            "ORDER BY SUM(CASE WHEN s.seatStatus = com.beyond.ticketing.seat.domain.SeatStatus.SOLD THEN s.price ELSE 0 END) DESC")
    List<Object[]> findScheduleSalesSummaryByOrganizer(@Param("email") String email, Pageable pageable);
}
