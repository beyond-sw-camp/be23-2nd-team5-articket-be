package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.member.domain.Member;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ConcertRepository extends JpaRepository<Concert, Long> {
    Page<Concert> findAll(Specification<Concert> specification, Pageable pageable);

    // 내 공연 목록
    Page<Concert> findByMember(Member member, Pageable pageable);

    // 내 공연 목록 + 키워드 검색
    @Query("SELECT c FROM Concert c WHERE c.member = :member AND (:keyword IS NULL OR c.title LIKE %:keyword%)")
    Page<Concert> findByMemberAndTitleContaining(@Param("member") Member member, @Param("keyword") String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    List<Concert> findByMember(Member member);

    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    Page<Concert> findBySeatMapVenueIdAndStatus(Long venueId, ConcertStatus status, Pageable pageable);
    // venue의 공개 공연 (UPCOMING, AVAILABLE 등)
    default Page<Concert> findPublishedByVenueId(Long venueId, Pageable pageable) {
        return findBySeatMapVenueIdAndStatus(venueId, ConcertStatus.AVAILABLE, pageable);
    }

    // 어드민용: 상태 관계없이 공연장의 모든 공연 조회
    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    Page<Concert> findBySeatMapVenueId(Long venueId, Pageable pageable);

    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    Page<Concert> findByStatus(ConcertStatus status, Pageable pageable);

    // SeatMapService.updateStatus 검증 로직용 (추가됨)
    boolean existsBySeatMapId(Long seatMapId);

    @Query("SELECT c, COUNT(od.id) as count " +
           "FROM OrderDetail od " +
           "JOIN od.order o " +
           "JOIN od.seat s " +
           "JOIN s.schedule cs " +
           "JOIN cs.concert c " +
           "WHERE o.created_time BETWEEN :start AND :end " +
           "AND (:category IS NULL OR c.category = :category) " +
           "AND c.status = com.beyond.ticketing.concert.domain.ConcertStatus.AVAILABLE " +
           "GROUP BY c.id " +
           "ORDER BY count DESC")
    Page<Object[]> findRanking(@Param("start") LocalDateTime start,
                                @Param("end") LocalDateTime end,
                                @Param("category") ConcertCategory category,
                                Pageable pageable);

    @Query("SELECT COUNT(od.id) " +
           "FROM OrderDetail od " +
           "JOIN od.order o " +
           "JOIN od.seat s " +
           "JOIN s.schedule cs " +
           "JOIN cs.concert c " +
           "WHERE o.created_time BETWEEN :start AND :end " +
           "AND (:category IS NULL OR c.category = :category) " +
           "AND c.status = com.beyond.ticketing.concert.domain.ConcertStatus.AVAILABLE")
    Long getTotalBookingCount(@Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end,
                              @Param("category") ConcertCategory category);

    /**
     * 관심 아티스트의 공연 추천 - 공연 레벨 캐스팅(ConcertPerformer) 기준으로 조회.
     * 회차별 중복 없이 공연 단위로 deduplicate된 결과를 반환.
     */
    @Query("SELECT DISTINCT c FROM Concert c " +
           "WHERE c.id IN (SELECT cp.concert.id FROM ConcertPerformer cp WHERE cp.performer.id IN :performerIds) " +
           "AND c.status IN :statuses")
    Page<Concert> findByPerformerIdsViaMainCast(
            @Param("performerIds") List<Long> performerIds,
            @Param("statuses") List<ConcertStatus> statuses,
            Pageable pageable
    );

    /**
     * 나의 공연 비서 - 좋아요한 공연 OR 팔로우한 아티스트의 공연을 공연 단위로 조회.
     * 같은 공연이 회차 수만큼 중복 노출되지 않도록 Concert 레벨에서 DISTINCT 처리.
     */
    @Query("SELECT DISTINCT c FROM Concert c " +
           "WHERE c.id IN :concertIds " +
           "OR c.id IN (SELECT cp.concert.id FROM ConcertPerformer cp WHERE cp.performer.id IN :performerIds)")
    Page<Concert> findByLikedConcertIdsOrPerformerIds(
            @Param("concertIds") List<Long> concertIds,
            @Param("performerIds") List<Long> performerIds,
            Pageable pageable
    );

}
