package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface SeatMapRepository extends JpaRepository<SeatMap,Long> {

    /** 공연장을 선택후 배치도 생성시, 배치도의 이름별 버전증가 위한 쿼리
    * ex) 1번 공연장 - VIP확장형 ver1 , VIP확장형 ver2, 콘서트형 ver1, 콘서트형 ver2 등 생성 가능
    * MAX()는 결과가 없으면 null을 반환 -> 따라서 Long
     */
    @Query("SELECT MAX(s.version) FROM SeatMap s WHERE s.venue.id = :venueId AND s.name = :name")
    Long findMaxVersionByVenueIdAndName(@Param("venueId") Long venueId,
                                           @Param("name") String name);

    /**
     *     SeatMap은 무조건 조회
     *     section이 있으면 같이 가져옴
     *     없으면 sectionList는 빈 컬렉션 (left join)
     */
    @Query("select sm from SeatMap sm left join fetch sm.sectionList where sm.id = :id")
    Optional<SeatMap> findByIdWithSections(Long id);

    // 상태값으로 배치도 목록 조회 (추후 활용, 미사용중)
    List<SeatMap> findBySeatMapStatus(SeatMapStatus status);

    // 일반 사용자용: PUBLISHED 상태만 (sectionList 제거 -> Batch Fetch로 해결)
    @EntityGraph(attributePaths = {"venue"}) // N+1 방지
    @Query("SELECT s FROM SeatMap s WHERE s.venue.id = :venueId " +
            "AND s.seatMapStatus = 'PUBLISHED'")
    Page<SeatMap> findActiveByVenueId(@Param("venueId") Long venueId, Pageable pageable);

    // 관리자용: DRAFT/PUBLISHED/ARCHIVED 모든 상태 조회 (sectionList 제거 -> Batch Fetch로 해결)
    @EntityGraph(attributePaths = {"venue"})
    @Query("SELECT s FROM SeatMap s WHERE s.venue.id = :venueId ORDER BY s.version ASC")
    Page<SeatMap> findAllByVenueId(@Param("venueId") Long venueId, Pageable pageable);

    @Query("SELECT COUNT(s) FROM SeatMap s WHERE s.venue.id = :venueId AND s.seatMapStatus = :status")
    long countByVenueIdAndStatus(@Param("venueId") Long venueId, @Param("status") SeatMapStatus status);

    long countByVenueId(Long venueId);
}
