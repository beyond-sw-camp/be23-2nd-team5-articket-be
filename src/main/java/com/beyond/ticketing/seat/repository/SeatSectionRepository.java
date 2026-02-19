package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatSectionRepository extends JpaRepository<SeatSection, Long> {

    /**
     * 특정 배치도(SeatMap)에 속한 모든 섹션 조회
     */
    List<SeatSection> findBySeatMapId(Long seatMapId);

    /**
     * 특정 배치도(SeatMap)에 속한 섹션 개수 조회 (현재 미활용)
     */
    long countBySeatMapId(Long seatMapId);

    /**
     * 배치도 hard delete
     */
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM SeatSection ss WHERE ss.id = :sectionId")
    void deleteBySeatSectionId(@Param("sectionId") Long sectionId);
}
