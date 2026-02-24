package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.dto.seatLayoutDto.SeatLayoutDto;
import com.beyond.ticketing.seat.dto.seatDefinitionDto.SeatDefinitionResDto;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class SeatDefinitionService {

    private final SeatDefinitionRepository seatDefinitionRepository;
    private final SeatRepository seatRepository;

    @Autowired
    public SeatDefinitionService(
            SeatDefinitionRepository seatDefinitionRepository,
            SeatRepository seatRepository) {
        this.seatDefinitionRepository = seatDefinitionRepository;
        this.seatRepository = seatRepository;
    }

    /**
     * 특정 구역(섹션)에 속한 모든 좌석 정의 조회
     */
    @Transactional(readOnly = true)
    public List<SeatDefinitionResDto> findBySectionId(Long sectionId) {
        List<SeatDefinition> definitions = seatDefinitionRepository.findBySeatSectionId(sectionId);
        return definitions.stream()
                .map(SeatDefinitionResDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * 좌석 하나의 등급 수정
     */
    public SeatDefinitionResDto updateGrade(Long definitionId, String grade) {
        SeatDefinition seatDefinition = seatDefinitionRepository.findById(definitionId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 좌석 정의입니다."));

        /**
         * SeatSection을 통해 SeatMap 접근
         * "수정 가능한 상태인지" 검증
          */
        validateSeatMapEditable(seatDefinition.getSeatSection().getSeatMap());

        // 이 좌석 정의에 연결된 실제 판매 좌석이 있으면 수정 불가
        if (seatRepository.existsBySeatDefinitionId(definitionId)) {
            throw new IllegalStateException("이미 판매된 좌석의 등급은 변경할 수 없습니다.");
        }

        seatDefinition.updateGrade(grade);
        return SeatDefinitionResDto.fromEntity(seatDefinition);
    }

    /**
     * 여러 좌석의 등급을 한 번에 수정
     */
    public int updateGradesBulk(List<Long> definitionIds, String grade) {

        // 1. 요청 ID 목록이 비어있으면 아무것도 안 하고 0 반환
        if (definitionIds == null || definitionIds.isEmpty()) {
            return 0;
        }

        // 2. ID 목록으로 좌석 정의 전부 조회. DB에 실제로 없으면 0 반환
        List<SeatDefinition> definitions = seatDefinitionRepository.findAllById(definitionIds);
        if (definitions.isEmpty()) {
            return 0;
        }

        /**
         * 3. 모든 좌석이 같은 SeatSection에 속하는지 확인 (같은 섹션이면 같은 SeatMap)
         *  distinct로 섹션 개수 세기
          */
        long sectionCount = definitions.stream()
                .map(seatDefinition -> seatDefinition.getSeatSection().getId())
                .distinct()
                .count();

        if (sectionCount > 1) {
            throw new IllegalArgumentException("서로 다른 섹션의 좌석을 한 번에 수정할 수 없습니다.");
        }

        // 4. SeatMap 수정 가능 상태인지 검증
        SeatMap seatMap = definitions.get(0).getSeatSection().getSeatMap();
        validateSeatMapEditable(seatMap);

        // 5. 판매된 좌석이 포함되어 있는지 확인
        if (seatRepository.existsByDefinitionIds(definitionIds)) {
            throw new IllegalStateException("이미 판매된 좌석이 포함되어 있어 수정할 수 없습니다.");
        }

        // 6. 등급 일괄 수정
        definitions.forEach(seatDefinition -> seatDefinition.updateGrade(grade));

        return definitions.size();
    }

    /**
     * "수정 가능한 상태인지" 검증
     * SeatMap 객체를 직접 받아서 검증 (ID가 아닌)
     */
    private void validateSeatMapEditable(SeatMap seatMap) {
        if (seatMap == null) {
            throw new EntityNotFoundException("배치도를 찾을 수 없습니다.");
        }

        if (seatMap.getSeatMapStatus() != SeatMapStatus.DRAFT) {
            throw new IllegalStateException("현재 상태에서는 좌석을 수정할 수 없습니다. DRAFT 상태만 수정 가능합니다.");
        }
    }

    /**
     * 주최자용
     * 좌석 등급 목록 조회 API (화면 렌더링용)
      */
    @Transactional(readOnly = true)
    public List<String> findDistinctGrades(Long seatMapId) {
        List<String> gradeList = seatDefinitionRepository.findDistinctGradesBySeatMapId(seatMapId);
        return gradeList;
    }

    /**
     * 좌석 구역 레이아웃 업데이트 API
     */
    @Transactional
    public void updateLayout(Long sectionId, List<SeatLayoutDto> layoutDtos) {
        // DTO 리스트를 순회하며 개별 SeatDefinition 업데이트
        for (SeatLayoutDto dto : layoutDtos) {
            SeatDefinition def = seatDefinitionRepository.findById(dto.getDefinitionId())
                    .orElseThrow(() -> new EntityNotFoundException("좌석을 찾을 수 없습니다."));
            def.updateLayout(dto.getGrade(), dto.getIsVisible());
        }
    }
}