package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
import com.beyond.ticketing.seat.factory.SeatDefinitionFactory;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.seat.repository.SeatSectionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class SeatSectionService {

    private final SeatMapRepository seatMapRepository;
    private final SeatSectionRepository seatSectionRepository;
    private final SeatDefinitionRepository seatDefinitionRepository;
    private final SeatDefinitionFactory seatDefinitionFactory;
    private final SeatRepository seatRepository;

    @Autowired
    public SeatSectionService(
            SeatMapRepository seatMapRepository, SeatSectionRepository seatSectionRepository,
            SeatDefinitionRepository seatDefinitionRepository,
            SeatDefinitionFactory seatDefinitionFactory,
            SeatRepository seatRepository) {
        this.seatMapRepository = seatMapRepository;
        this.seatSectionRepository = seatSectionRepository;
        this.seatDefinitionRepository = seatDefinitionRepository;
        this.seatDefinitionFactory = seatDefinitionFactory;
        this.seatRepository = seatRepository;
    }
    /**
     * 기존 배치도에 섹션 추가 (seatMapId로 섹션 생성)
     * 섹션 생성과 동시에 해당 섹션의 좌석 정의도 자동 생성
     */
    public SeatSection createSection(Long seatMapId, SeatSectionCreateDto sectionDto) {
        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));

        return createSectionWithSeatDefinitions(seatMap, sectionDto);
    }

    /**
     * 섹션 생성 및 해당 섹션의 모든 좌석 정의(SEAT_DEFINITION) 자동 생성
     * rules가 있으면 규칙 기반, 없으면 initialGrade로 일괄 적용
     */
    public SeatSection createSectionWithSeatDefinitions(SeatMap seatMap, SeatSectionCreateDto sectionDto) {
        // 1. 섹션 생성
        SeatSection section = sectionDto.toEntity(seatMap);
        seatSectionRepository.save(section);

        // 2. Factory를 통한 좌석 정의 생성 (rules 포함)
        List<SeatDefinition> seatDefinitions = seatDefinitionFactory.createSeatDefinitions(
                section,
                sectionDto.getTotalRow(),
                sectionDto.getSeatsPerRow(),
                sectionDto.getInitialGrade(),
                sectionDto.getRules()  // rules 전달
        );

        // 3. 일괄 저장
        seatDefinitionRepository.saveAll(seatDefinitions);
        return section;
    }

    /**
     * 섹션 수정 (기존 좌석 정의 hard delete 후 재생성) + (initialGrade 있음)
     * 실제 판매 좌석 사용 여부 확인
     */
    public SeatSection updateSection(Long sectionId, SeatSectionCreateDto sectionDto) {
        SeatSection section = seatSectionRepository.findById(sectionId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 섹션입니다."));

        // 1. 이 섹션의 좌석 정의가 실제 판매 좌석에서 사용 중인지 확인
        boolean isUsedSeats = seatRepository.existsBySeatSectionId(sectionId);

        if (isUsedSeats) {
            throw new IllegalStateException("이미 판매된 좌석이 있어 섹션을 수정할 수 없습니다. 새 버전의 배치도를 생성하거나 공연 일정을 확인해주세요.");
        }

        // 2. 사용 중이지 않으면 기존 좌석 정의 hard delete
        seatDefinitionRepository.deleteBySeatSectionId(sectionId);

        // 3. 섹션 정보 업데이트
        section.update(sectionDto.getName(), sectionDto.getDisplayColor(), sectionDto.getTotalRow(), sectionDto.getSeatsPerRow());

        // 4. Factory를 통한 좌석 정의 재생성
        List<SeatDefinition> seatDefinitions = seatDefinitionFactory.createSeatDefinitions(
                section,
                sectionDto.getTotalRow(),
                sectionDto.getSeatsPerRow(),
                sectionDto.getInitialGrade(),
                sectionDto.getRules()  // rules 전달
        );
        // 5. 섹션 정보 및 좌석 정의 저장
        seatSectionRepository.save(section);
        seatDefinitionRepository.saveAll(seatDefinitions);
        return section;
    }

    /**
     * 섹션 hard delete (연관 좌석 정의 함께 hard delete)
     * 실제 판매 좌석 사용 여부 확인
     */
    public void deleteSection(Long sectionId) {
        SeatSection section = seatSectionRepository.findById(sectionId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 섹션입니다."));

        // 1. 이 섹션의 좌석 정의가 실제 판매 좌석에서 사용 중인지 확인
        boolean hasUsedSeats = seatRepository.existsBySeatSectionId(sectionId);

        if (hasUsedSeats) {
            throw new IllegalStateException("이미 판매된 좌석이 있어 섹션을 수정할 수 없습니다. 새 버전의 배치도를 생성하거나 공연 일정을 확인해주세요.");
        }

        // 2. 사용 중이지 않으면 좌석 정의 hard delete
        // 좌석 정의 먼저 hard delete (FK 때문에 순서 지키기)
        seatDefinitionRepository.deleteBySeatSectionId(sectionId);

        // 3. 섹션 hard delete
        seatSectionRepository.deleteBySeatSectionId(sectionId);
    }

    /**
     * 배치도별 섹션 목록 조회
     */
    @Transactional(readOnly = true)
    public List<SeatSection> findSectionsBySeatMapId(Long seatMapId) {
        return seatSectionRepository.findBySeatMapId(seatMapId);
    }

    /**
     * 특정 구역(Section) 단건 조회
     */
    @Transactional(readOnly = true)
    public SeatSection findById(Long sectionId) {
        return seatSectionRepository.findById(sectionId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 구역입니다. ID: " + sectionId));
    }
}
