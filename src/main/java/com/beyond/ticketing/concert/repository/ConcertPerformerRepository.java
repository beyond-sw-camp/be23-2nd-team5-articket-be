package com.beyond.ticketing.concert.repository;

import com.beyond.ticketing.concert.domain.ConcertPerformer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConcertPerformerRepository extends JpaRepository<ConcertPerformer, Long> {

    /** 공연 상세 페이지 - 이 공연의 전체 출연진 */
    List<ConcertPerformer> findByConcertId(Long concertId);

    /** 아티스트 상세 페이지 - 이 아티스트가 출연하는 공연 목록 */
    @Query("SELECT cp FROM ConcertPerformer cp JOIN FETCH cp.concert WHERE cp.performer.id = :performerId")
    List<ConcertPerformer> findByPerformerId(@Param("performerId") Long performerId);

    /** 공연 레벨 캐스팅 단건 조회 (수정/삭제 시 사용) */
    Optional<ConcertPerformer> findByConcertIdAndPerformerId(Long concertId, Long performerId);

    /**
     * 나의 공연 비서 - 팔로우한 아티스트 태그 생성용 batch 조회.
     */

    @Query("SELECT cp FROM ConcertPerformer cp JOIN FETCH cp.performer " +
           "WHERE cp.concert.id IN :concertIds AND cp.performer.id IN :performerIds")
    List<ConcertPerformer> findByConcertIdsAndPerformerIds(
            @Param("concertIds") List<Long> concertIds,
            @Param("performerIds") List<Long> performerIds
    );
}