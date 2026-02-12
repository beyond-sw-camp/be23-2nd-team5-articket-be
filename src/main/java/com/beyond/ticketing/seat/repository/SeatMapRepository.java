package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatMapRepository extends JpaRepository<SeatMap,Long> {

    // 공연장을 선택후 배치도 생성시, 배치도의 이름별 버전증가 위한 쿼리
    // ex) 1번 공연장 - VIP확장형 ver1 , VIP확장형 ver2, 콘서트형 ver1, 콘서트형 ver2 등 생성 가능
    // MAX()는 결과가 없으면 null을 반환 -> 따라서 Integer
    @Query("SELECT MAX(s.version) FROM SeatMap s WHERE s.venue.id = :venueId AND s.name = :name")
    Integer findMaxVersionByVenueIdAndName(@Param("venueId") Long venueId,
                                           @Param("name") String name);
}
