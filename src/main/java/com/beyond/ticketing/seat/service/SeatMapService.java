package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.repository.ConcertRepository;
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
import com.beyond.ticketing.seat.repository.SeatSectionRepository;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.repository.VenueRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class SeatMapService {

    private final SeatMapRepository seatMapRepository;
    private final VenueRepository venueRepository;
    private final SeatSectionService seatSectionService;
    private final SeatDefinitionRepository seatDefinitionRepository;
    private final SeatSectionRepository seatSectionRepository;
    private final ConcertRepository concertRepository;


    @Autowired
    public SeatMapService(
            SeatMapRepository seatMapRepository,
            VenueRepository venueRepository,
            SeatSectionService seatSectionService,
            SeatDefinitionRepository seatDefinitionRepository,
            SeatSectionRepository seatSectionRepository, ConcertRepository concertRepository) {
        this.seatMapRepository = seatMapRepository;
        this.venueRepository = venueRepository;
        this.seatSectionService = seatSectionService;
        this.seatDefinitionRepository = seatDefinitionRepository;
        this.seatSectionRepository = seatSectionRepository;
        this.concertRepository = concertRepository;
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

        // 이름만 변경된 경우니 버전 재계산 및 업데이트
        if (dto.getName() != null && !dto.getName().equals(seatMap.getName())) {
            Long maxVersion = seatMapRepository.findMaxVersionByVenueIdAndName(
                    seatMap.getVenue().getId(), dto.getName());
            Long newVersion = (maxVersion == null) ? 1 : maxVersion + 1;
            seatMap.updateNameAndVersion(dto.getName(), newVersion);
        }
    }

    /**
     * 배치도 상태 변경(DRAFT, PUBLISHED, ARCHIVED)
     */
    public void updateStatus(Long seatMapId, SeatMapStatus status) {
        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));

        // 좌석배치도의 구역(섹션)이 있어야만 PUBLISHED 가능
        if (status == SeatMapStatus.PUBLISHED) {
            List<SeatSection> sections = seatSectionService.findSectionsBySeatMapId(seatMapId);
            if (sections.isEmpty()) {
                throw new IllegalStateException("섹션이 없는 배치도는 PUBLISHED 상태로 변경할 수 없습니다.");
            }
        }

        // 콘서트에 연결되어 있는지 확인 (콘서트 연결되어 있으면 배치도 상태 변경 불가)
        if (concertRepository.existsBySeatMapId(seatMapId)) {
            throw new IllegalStateException("이미 공연에 연결된 배치도는 상태를 변경할 수 없습니다.");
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

    // 레이아웃 저장 API
    @Transactional
    public void updateLayout(Long seatMapId, VenueLayoutUpdateDto layoutDto) {

        SeatMap seatMap = seatMapRepository.findById(seatMapId)
                .orElseThrow(() -> new EntityNotFoundException("배치도를 찾을 수 없습니다."));

        if (seatMap.getSeatMapStatus() == SeatMapStatus.PUBLISHED) {
            throw new IllegalStateException("이미 게시된 배치도는 수정할 수 없습니다.");
        }

        // 화면에서 넘어온 section 목록 안전하게 받기
        // 프론트에서 sections가 없을 수도 있으니 null 대신 빈 리스트로 바꿈 (NullPointerException 방지)
        List<SectionLayoutDto> sectionDtos = layoutDto.getSections() == null
                ? Collections.emptyList()
                : layoutDto.getSections();

        // 현재 화면(payload)에 포함된 기존 section id 목록
        // 프론트가 보낸 section들 중 기존 DB에 있던 section들만 골라냄
        // 신규 section은 아직 DB id가 없으므로 id == null
        Set<Long> incomingSectionIds = sectionDtos.stream()
                .map(SectionLayoutDto::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // DB에 있는 기존 section 중 payload에 없는 것은 삭제
        // 프론트 payload에 없는 section은 “화면에서 삭제한 것”으로 간주 (= 현재 화면 상태를 DB와 동기화하기 위한 삭제 처리)
        List<SeatSection> existingSections = seatSectionRepository.findBySeatMapId(seatMapId);
        for (SeatSection existingSection : existingSections) {
            if (!incomingSectionIds.contains(existingSection.getId())) {
                seatSectionService.deleteSection(existingSection.getId());
            }
        }

        // 여러 stage 저장 (stages 배열이 있으면 stageListJson으로 저장)
        if (layoutDto.getStages() != null && !layoutDto.getStages().isEmpty()) {
            try {
                String json = new ObjectMapper().writeValueAsString(layoutDto.getStages());
                seatMap.updateStageList(json);
                // 하위 호환: 첫 번째 stage를 단일 stage 필드에도 반영
                VenueLayoutUpdateDto.StageItemDto first = layoutDto.getStages().get(0);
                seatMap.updateStage(first.getX(), first.getY(), first.getWidth(), first.getHeight(), first.getRotation());
            } catch (Exception e) {
                throw new RuntimeException("stage 정보 저장 실패: " + e.getMessage());
            }
        } else {
            // stages 배열 없음 → 기존 단일 stage 필드로 폴백
            seatMap.updateStage(
                    layoutDto.getStageX(),
                    layoutDto.getStageY(),
                    layoutDto.getStageWidth(),
                    layoutDto.getStageHeight(),
                    layoutDto.getStageRotation()
            );
        }

        // 썸네일 업데이트
        if (layoutDto.getThumbnailUrl() != null) {
            seatMap.updateThumbnail(layoutDto.getThumbnailUrl());
        }

        // 현재 화면에 있는 section들을 하나씩 순회
        for (SectionLayoutDto secDto : sectionDtos) {
            // sectionId가 null이면 신규 구역 생성 후 다음으로 이동
            if (secDto.getId() == null) {
                /**
                 *  rules를 SeatSectionCreateDto.SeatRule로 변환
                 *  프론트의 좌석 규칙(rules)을
                 * SeatSectionCreateDto가 쓰는 내부 규칙 형태로 바꿈
                 * 이 규칙은:
                 * 몇 행/몇 열인지, 좌석 등급이 뭔지, 표시/비표시인지 담고 있음
                  */
                List<SeatSectionCreateDto.SeatRule> seatRules = null;
                if (secDto.getRules() != null && !secDto.getRules().isEmpty()) {
                    seatRules = secDto.getRules().stream()
                            .map(rule -> new SeatSectionCreateDto.SeatRule(
                                    rule.getRows(),
                                    rule.getCols(),
                                    rule.getGrade(),
                                    rule.getVisible()
                            ))
                            .collect(java.util.stream.Collectors.toList());
                }

                // 신규 section 생성용 DTO 만들기
                SeatSectionCreateDto createDto = SeatSectionCreateDto.builder()
                        .name(secDto.getName())
                        .totalRow(secDto.getTotalRow() != null ? secDto.getTotalRow() : 5)
                        .seatsPerRow(secDto.getSeatsPerRow() != null ? secDto.getSeatsPerRow() : 5)
                        .initialGrade(secDto.getInitialGrade() != null ? secDto.getInitialGrade() : "R")
                        .xPos(secDto.getXPos() != null ? secDto.getXPos() : 0.0)
                        .yPos(secDto.getYPos() != null ? secDto.getYPos() : 0.0)
                        .rotation(secDto.getRotation() != null ? secDto.getRotation() : 0.0)
                        .rowLabelType(secDto.getRowLabelType() != null ? secDto.getRowLabelType() : "left")
                        .rules(seatRules)
                        .build();
                // 신규 section 생성
                seatSectionService.createSection(seatMapId, createDto);
                continue;
            }

            // 기존 section이면 DB에서 로드
            //  seatSectionService.findById()는 @Transactional(readOnly=true) 메서드라
            //   Hibernate FlushMode가 MANUAL로 설정돼 dirty checking이 동작하지 않을 수 있음.
            //   Repository를 직접 사용하여 현재 writable 트랜잭션 안에서 엔티티를 로드.
            SeatSection section = seatSectionRepository.findById(secDto.getId())
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 구역입니다. ID: " + secDto.getId()));

            // 기존 section 위치/회전 업데이트
            section.updatePosition(secDto.getXPos(), secDto.getYPos(), secDto.getRotation());

            // section 이름 수정
            if (secDto.getName() != null && !secDto.getName().isBlank()) {
                section.updateName(secDto.getName());
            }
            // row label 방향 수정
            if (secDto.getRowLabelType() != null) {
                section.updateRowLabelType(secDto.getRowLabelType());
            }

            // dirty checking에만 의존하지 않고 명시적으로 save 호출하여 DB 반영 보장
            seatSectionRepository.save(section);

            // 좌석 목록이 있을 때만 개별 좌석 업데이트
            if (secDto.getSeats() != null && !secDto.getSeats().isEmpty()) {
                for (SeatLayoutDto seatDto : secDto.getSeats()) {
                    if (seatDto.getId() == null) continue; // ID 없는 좌석(미저장)은 건너뜀
                    SeatDefinition def = seatDefinitionRepository.findById(seatDto.getId())
                            .orElseThrow(() -> new EntityNotFoundException("좌석을 찾을 수 없습니다."));
                    // 좌석 속성 수정
                    def.updateLayout(seatDto.getGrade(), seatDto.getIsVisible());
                    // dirty checking에만 의존하지 않고 명시적으로 save 호출하여 DB 반영 보장
                    seatDefinitionRepository.save(def);
                }
            }
        }
        // seatMap 즉시 flush
        seatMapRepository.saveAndFlush(seatMap);
        // 다시 조회했을 때 최신 좌표가 보이게
        seatSectionRepository.flush();
        // 좌석 등급/visible 수정 사항을 즉시 반영
        seatDefinitionRepository.flush();
    }
}
