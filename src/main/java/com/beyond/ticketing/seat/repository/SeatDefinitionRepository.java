package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeatDefinitionRepository extends JpaRepository<SeatDefinition, Long> {

    List<SeatDefinition> findBySeatSectionId(Long sectionId);

    long countBySeatSectionId(Long sectionId);

    /**
     * 섹션에 속한 모든 좌석 정의 hard delete
     * 많은 좌석이 delete 된다면 메서드 안쓰고, Repository에서 처리 (매번 500~2000개 UPDATE 날리면 비효율)
     * clearAutomatically = true 는 벌크 DELETE 후 영속성 컨텍스트 초기화
     * 벌크 쿼리 실행 후 JPA 메모리를 강제로 비워서 DB랑 동기화
     * 이러면 DB에 DELETE 쿼리 딱 1번만 날아가서 N+1 발생하지 않음.
     */
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM SeatDefinition sd WHERE sd.seatSection.id = :sectionId")
    void deleteBySeatSectionId(@Param("sectionId") Long sectionId);

}