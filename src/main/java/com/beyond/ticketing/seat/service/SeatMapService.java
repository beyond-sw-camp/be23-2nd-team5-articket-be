package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.dto.seatLayoutDto.SeatLayoutDto;
import com.beyond.ticketing.seat.dto.seatLayoutDto.SectionLayoutDto;
import com.beyond.ticketing.seat.dto.seatLayoutDto.VenueLayoutUpdateDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapCreateReqDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapCreateResDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapUpdateDto;
import com.beyond.ticketing.seat.dto.seatMapDto.SeatMapWithSectionsCreateDto;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.repository.VenueRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SeatMapService {

    private final SeatMapRepository seatMapRepository;
    private final VenueRepository venueRepository;
    private final SeatSectionService seatSectionService;
    private final SeatDefinitionRepository seatDefinitionRepository;


    @Autowired
    public SeatMapService(
            SeatMapRepository seatMapRepository,
            VenueRepository venueRepository,
            SeatSectionService seatSectionService, SeatDefinitionRepository seatDefinitionRepository) {
        this.seatMapRepository = seatMapRepository;
        this.venueRepository = venueRepository;
        this.seatSectionService = seatSectionService;
        this.seatDefinitionRepository = seatDefinitionRepository;
    }

    /**
     * 배치도만 생성 (섹션 없이)
     */
    public SeatMapCreateResDto save(SeatMapCreateReqDto reqDto) {
        Venue venue = venueRepository.findById(reqDto.getVenueId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 공연장입니다."));

        Long maxVersion = seatMapRepository.findMaxVersionByVenueIdAndName(
                reqDto.getVenueId(), reqDto.getName());
        Long newVersion = (maxVersion == null) ? 1 : maxVersion + 1;

        SeatMap seatMap = reqDto.toEntity(venue, newVersion);
        seatMapRepository.save(seatMap);
        return SeatMapCreateResDto.fromEntity(seatMap);
    }

    /**
     * 배치도와 섹션들을 함께 생성 (섹션 1개 또는 여러 개)
     */
    public SeatMapCreateResDto saveWithSections(SeatMapWithSectionsCreateDto reqDto) {
        Venue venue = venueRepository.findById(reqDto.getVenueId())
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 공연장입니다."));

        Long maxVersion = seatMapRepository.findMaxVersionByVenueIdAndName(
                reqDto.getVenueId(), reqDto.getName());
        Long newVersion = (maxVersion == null) ? 1 : maxVersion + 1;

        SeatMap seatMap = reqDto.toEntity(venue, newVersion);
        seatMapRepository.save(seatMap);

        if (reqDto.getSections() != null && !reqDto.getSections().isEmpty()) {
            for (SeatSectionCreateDto sectionCreateDto : reqDto.getSections()) {
                seatSectionService.createSectionWithSeatDefinitions(seatMap, sectionCreateDto);
            }
        }

        return SeatMapCreateResDto.fromEntity(seatMap);
    }
    /**
     * 배치도 이름 수정
     * 좌석 행,열을 수정하려면 새 버전 배치도 작성 (기존에 생성된 좌석 개수와 안 맞게 됨)
     */
    public void updateName(Long seatMapId, SeatMapUpdateDto dto) {
        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));

        if (seatMap.getSeatMapStatus() == SeatMapStatus.PUBLISHED) {
            throw new IllegalStateException("PUBLISHED 상태인 배치도는 수정할 수 없습니다.");
        }

        seatMap.updateName(dto);
    }

    /**
     * 배치도 상태 변경(DRAFT, PUBLISHED, ARCHIVED)
     */
    public void updateStatus(Long seatMapId, SeatMapStatus status) {
        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));

        // 섹션 있어야만 PUBLISHED 가능
        if (status == SeatMapStatus.PUBLISHED) {
            List<SeatSection> sections = seatSectionService.findSectionsBySeatMapId(seatMapId);
            if (sections.isEmpty()) {
                throw new IllegalStateException("섹션이 없는 배치도는 PUBLISHED 상태로 변경할 수 없습니다.");
            }
        }
        seatMap.updateStatus(status);
    }

    /**
     * 배치도 조회 (섹션 조회용)
     */
    @Transactional(readOnly = true)
    public SeatMap findById(Long seatMapId) {
        return seatMapRepository.findByIdWithSections(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));
    }

    // 레이아웃 업데이트 API
    @Transactional
    public void updateLayout(Long seatMapId, VenueLayoutUpdateDto layoutDto) {
        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("배치도를 찾을 수 없습니다."));

        if (seatMap.getSeatMapStatus() == SeatMapStatus.PUBLISHED) {
            throw new IllegalStateException("이미 게시된 배치도는 수정할 수 없습니다.");
        }

        for (SectionLayoutDto secDto : layoutDto.getSections()) {
            // 1. 구역(Section) 위치/회전 업데이트
            SeatSection section = seatSectionService.findById(secDto.getSectionId());
            section.updatePosition(secDto.getXPos(), secDto.getYPos(), secDto.getRotation());

            // 2. 이름이 전달된 경우 업데이트
            if (secDto.getName() != null && !secDto.getName().isBlank()) {
                section.updateName(secDto.getName());
            }

            // 3. 좌석 목록이 있을 때만 개별 좌석 업데이트 (없으면 건너뜀)
            if (secDto.getSeats() != null && !secDto.getSeats().isEmpty()) {
                for (SeatLayoutDto seatDto : secDto.getSeats()) {
                    SeatDefinition def = seatDefinitionRepository.findById(seatDto.getDefinitionId())
                            .orElseThrow(() -> new EntityNotFoundException("좌석을 찾을 수 없습니다."));
                    def.updateLayout(seatDto.getGrade(), seatDto.getIsVisible());
                }
            }
        }
    }
}
