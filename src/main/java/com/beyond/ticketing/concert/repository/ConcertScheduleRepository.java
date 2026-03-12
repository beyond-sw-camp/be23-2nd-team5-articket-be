package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


public interface ConcertScheduleRepository extends JpaRepository<ConcertSchedule, Long> {
    @Query("SELECT DISTINCT cs FROM ConcertSchedule cs " +
            "JOIN FETCH cs.concert c " +
            "WHERE c.id IN :concertIds " +
            "OR cs.id IN (SELECT pcs.concertScheduleId FROM PerformerConcertSchedule pcs WHERE pcs.performer.id IN :performerIds) " +
            "ORDER BY cs.playTime ASC")
    Page<ConcertSchedule> findByConcertIdsOrPerformerIds(
            @Param("concertIds") List<Long> concertIds,
            @Param("performerIds") List<Long> performerIds,
            Pageable pageable
    );

    @Query("SELECT cs FROM ConcertSchedule cs " +
            "JOIN FETCH cs.concert c " +
            "WHERE cs.id IN (SELECT pcs.concertScheduleId FROM PerformerConcertSchedule pcs WHERE pcs.performer.id IN :performerIds)")
    Page<ConcertSchedule> findByPerformerIds(@Param("performerIds") List<Long> performerIds, Pageable pageable);

    @Query("SELECT cs FROM ConcertSchedule cs " +
            "LEFT JOIN FETCH cs.concert c " +
            "WHERE c.id = :concertId " +
            "ORDER BY cs.playTime")
    Page<ConcertSchedule> findByConcertIdWithFetch(@Param("concertId") Long concertId, Pageable pageable);

    /**
     * 특정 배치도(공연장)에 해당 '날짜(Day)'에 이미 잡힌 스케줄이 있는지 확인
     */
    @Query("SELECT COUNT(cs) > 0 FROM ConcertSchedule cs " +
            "WHERE cs.concert.seatMap.id = :seatMapId " +
            "AND cs.playTime BETWEEN :startOfDay AND :endOfDay " +
            "AND (:excludeScheduleId IS NULL OR cs.id != :excludeScheduleId)") // ★ 핵심: 자기 자신 제외!
    boolean existsSchedules(
            @Param("seatMapId") Long seatMapId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay,
            @Param("excludeScheduleId") Long excludeScheduleId
    );

    // 1. [DRAFT -> READY] : 예매 시작 30일 전이 되면 READY로 변경
    @Modifying(clearAutomatically = true)
    @Query("UPDATE ConcertSchedule cs SET cs.status = 'READY' " +
            "WHERE cs.status = 'DRAFT' AND cs.bookingStart <= :readyTargetTime")
    int updateStatusToReady(@Param("readyTargetTime") LocalDateTime readyTargetTime);

    // 2. [READY -> OPEN] : 현재 시간이 예매 시작 시간(bookingStart)을 지나면 OPEN으로 변경
    @Modifying(clearAutomatically = true)
    @Query("UPDATE ConcertSchedule cs SET cs.status = 'OPEN' " +
            "WHERE cs.status = 'READY' AND cs.bookingStart <= :now")
    int updateStatusToOpen(@Param("now") LocalDateTime now);

    // 3. [OPEN -> CLOSED] : 현재 시간이 예매 종료 시간(bookingEnd)을 지나면 CLOSED로 변경
    @Modifying(clearAutomatically = true)
    @Query("UPDATE ConcertSchedule cs SET cs.status = 'CLOSED' WHERE cs.status = 'OPEN' AND cs.bookingEnd <= :now")
    int updateStatusToClosed(@Param("now") LocalDateTime now);

    @Modifying
    @Query("UPDATE Concert c SET c.status = 'AVAILABLE' WHERE EXISTS (SELECT 1 FROM ConcertSchedule cs WHERE cs.concert = c AND cs.status = 'OPEN')")
    int updateConcertStatusToAvailable();

    @Modifying
    @Query("UPDATE Concert c SET c.status = 'UPCOMING' WHERE c.status != 'AVAILABLE' AND EXISTS (SELECT 1 FROM ConcertSchedule cs WHERE cs.concert = c AND cs.status = 'READY')")
    int updateConcertStatusToUpcoming();

    @Modifying
    @Query("UPDATE Concert c SET c.status = 'CLOSED' WHERE NOT EXISTS (SELECT 1 FROM ConcertSchedule cs WHERE cs.concert = c AND cs.status != 'CLOSED') AND EXISTS (SELECT 1 FROM ConcertSchedule cs WHERE cs.concert = c)")
    int updateConcertStatusToClosed();

    @Query("SELECT cs FROM ConcertSchedule cs " +
            "JOIN FETCH cs.concert c " +
            "JOIN FETCH c.seatMap sm " +
            "JOIN FETCH sm.venue v " +
            "JOIN FETCH sm.sectionList ss " +
            "WHERE cs.id = :scheduleId")
    Optional<ConcertSchedule> findDetailById(Long scheduleId);

    // 캘린더용: 특정 공연의 모든 회차를 시간순으로 조회
    @Query("SELECT cs FROM ConcertSchedule cs WHERE cs.concert.id = :concertId ORDER BY cs.playTime ASC")
    List<ConcertSchedule> findByConcertId(@Param("concertId") Long concertId);

    List<ConcertSchedule> findByPlayTimeBetween(LocalDateTime start, LocalDateTime end);

    /**
     * 주최자 소유 공연의 회차 선택 옵션 조회
     */
    @Query("SELECT sc.id, c.id, c.title, sc.playTime " +
            "FROM ConcertSchedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "ORDER BY c.title ASC, sc.playTime ASC")
    List<Object[]> findScheduleOptionsByOrganizer(@Param("email") String email);

    /**
     * 주최자 기준 오픈 예정 회차 조회
     */
    @Query("SELECT sc.id, c.id, c.title, sc.playTime, sc.status " +
            "FROM ConcertSchedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.status = com.beyond.ticketing.concert.domain.ConcertScheduleStatus.READY " +
            "ORDER BY sc.playTime ASC")
    List<Object[]> findUpcomingSchedulesByOrganizer(@Param("email") String email, Pageable pageable);

    /**
     * 주최자 기준 마감 임박 회차 조회
     * 현재는 OPEN 상태 회차를 공연일시 오름차순으로 보여준다.
     */
    @Query("SELECT sc.id, c.id, c.title, sc.playTime, sc.status " +
            "FROM ConcertSchedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.status = com.beyond.ticketing.concert.domain.ConcertScheduleStatus.OPEN " +
            "ORDER BY sc.playTime ASC")
    List<Object[]> findClosingSoonSchedulesByOrganizer(@Param("email") String email, Pageable pageable);

    /**
     * 주최자 기준 오픈 예정 공연 조회
     * - READY 회차가 있는 공연만
     * - 공연별 가장 빠른 READY 회차 시각을 대표값으로 사용
     */
    @Query("SELECT c.id, c.title, MIN(sc.playTime), COUNT(sc.id) " +
            "FROM ConcertSchedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.status = com.beyond.ticketing.concert.domain.ConcertScheduleStatus.READY " +
            "GROUP BY c.id, c.title " +
            "ORDER BY MIN(sc.playTime) ASC")
    List<Object[]> findUpcomingConcertAlertsByOrganizer(@Param("email") String email, Pageable pageable);

    /**
     * 주최자 기준 마감 임박 공연 조회
     * - OPEN 회차가 있는 공연만
     * - 공연별 가장 빠른 OPEN 회차 시각을 대표값으로 사용
     */
    @Query("SELECT c.id, c.title, MIN(sc.playTime), COUNT(sc.id) " +
            "FROM ConcertSchedule sc " +
            "JOIN sc.concert c " +
            "WHERE c.member.email = :email " +
            "AND sc.status = com.beyond.ticketing.concert.domain.ConcertScheduleStatus.OPEN " +
            "GROUP BY c.id, c.title " +
            "ORDER BY MIN(sc.playTime) ASC")
    List<Object[]> findClosingSoonConcertAlertsByOrganizer(@Param("email") String email, Pageable pageable);
}
