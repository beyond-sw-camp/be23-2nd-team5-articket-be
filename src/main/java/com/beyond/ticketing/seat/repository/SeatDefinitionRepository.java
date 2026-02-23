package com.beyond.ticketing.seat.repository;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeatDefinitionRepository extends JpaRepository<SeatDefinition, Long> {

    List<SeatDefinition> findBySeatSectionId(Long sectionId);

    // 구역의 총 좌석 수 (추후 활용)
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

    // 배치도(SeatMap)에 속한 모든 좌석 정의(SeatDefinition) 가져오기
    @Query("SELECT sd FROM SeatDefinition sd WHERE sd.seatSection.seatMap.id = :seatMapId")
    List<SeatDefinition> findBySeatMapId(@Param("seatMapId") Long seatMapId);

    /**
     * 프론트엔드가 화면을 그리기 위해 등급 목록을 조회하는 API
     * 등급 목록 조회 API (화면 렌더링용)
     * 주최자용
     * 주최자가 공연, 공연 스케줄 등록후
     */
    @Query("SELECT DISTINCT sd.gradeDefault FROM SeatDefinition sd WHERE sd.seatSection.seatMap.id = :seatMapId")
    List<String> findDistinctGradesBySeatMapId(@Param("seatMapId") Long seatMapId);
}