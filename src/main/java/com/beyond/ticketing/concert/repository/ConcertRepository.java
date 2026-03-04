package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.member.domain.Member;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConcertRepository extends JpaRepository<Concert, Long> {
    Page<Concert> findAll(Specification<Concert> specification, Pageable pageable);

    // 내 공연 목록
    Page<Concert> findByMember(Member member, Pageable pageable);

    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    List<Concert> findByMember(Member member);

    @EntityGraph(attributePaths = {"seatMap", "seatMap.venue"})
    Page<Concert> findBySeatMapVenueIdAndStatus(Long venueId, ConcertStatus status, Pageable pageable);
    // venue의 공개 공연 (PUBLISHED만)
    default Page<Concert> findPublishedByVenueId(Long venueId, Pageable pageable) {
        return findBySeatMapVenueIdAndStatus(venueId, ConcertStatus.PUBLISHED, pageable);
    }

    // SeatMapService.updateStatus 검증 로직용 (추가됨)
    boolean existsBySeatMapId(Long seatMapId);

}
