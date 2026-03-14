package com.beyond.ticketing.venue.service;

import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.seat.repository.SeatDefinitionRepository;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueAddress;
import com.beyond.ticketing.venue.domain.VenueStatus;
import com.beyond.ticketing.venue.dto.*;
import com.beyond.ticketing.venue.repository.VenueAddressRepositoy;
import com.beyond.ticketing.venue.repository.VenueRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 공연장(Venue) 및 공연장 주소 관리 서비스
 *
 * 권한 정보:
 * - COMMON: 모든 사용자 (목록 조회, 상세 조회, 검색)
 * - ADMIN: 관리자 (공연장 등록, 수정, 상태 관리)
 * - ORGANIZER: 주최자 (공연 개최 가능한 공연장 조회)
 */
@Service
@Transactional
public class VenueService {

    private final VenueRepository venueRepository;
    private final VenueAddressRepositoy venueAddressRepositoy;
    private final SeatMapRepository seatMapRepository;
    private final ConcertRepository concertRepository;
    private final SeatDefinitionRepository seatDefinitionRepository;

    @Autowired
    public VenueService(VenueRepository venueRepository, VenueAddressRepositoy venueAddressRepositoy, 
                        SeatMapRepository seatMapRepository, ConcertRepository concertRepository, 
                        SeatDefinitionRepository seatDefinitionRepository) {
        this.venueRepository = venueRepository;
        this.venueAddressRepositoy = venueAddressRepositoy;
        this.seatMapRepository = seatMapRepository;
        this.concertRepository = concertRepository;
        this.seatDefinitionRepository = seatDefinitionRepository;
    }

    /* ******************* COMMON ******************* */

    /**
     * 공연장 전체 목록 및 조건 검색 (이름, 주소, 통합 키워드)
     * @param pageable 페이징 정보
     * @param searchDto 검색 조건 (name, address, keyword)
     * @return 페이징된 공연장 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<VenueListDto> findAll(Pageable pageable, VenueSearchDto searchDto){
        Specification<Venue> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            
            // 이름 검색
            if(searchDto.getName() != null && !searchDto.getName().isBlank()){
                predicates.add(cb.like(root.get("name"), "%" + searchDto.getName()+"%"));
            }
            // 주소 검색
            if(searchDto.getAddress() != null && !searchDto.getAddress().isBlank()){
                predicates.add(cb.like(root.get("venueAddress").get("formattedAddress"), "%" + searchDto.getAddress()+"%"));
            }
            // 통합 키워드 검색 (이름 OR 주소)
            if(searchDto.getKeyword() != null && !searchDto.getKeyword().isBlank()){
                String kw = "%" + searchDto.getKeyword().trim() + "%";
                predicates.add(cb.or(
                    cb.like(root.get("name"), kw), 
                    cb.like(root.get("venueAddress").get("formattedAddress"), kw)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        
        return venueRepository.findAll(spec, pageable)
                .map(v -> VenueListDto.fromEntity(v, seatMapRepository.countByVenueId(v.getId())));
    }

    /**
     * 공연장 ID로 상세 정보 조회
     * @param id 공연장 ID
     * @return 공연장 상세 정보 DTO
     */
    @Transactional(readOnly = true)
    public VenueDetailDto findById(Long id){ 
        return VenueDetailDto.fromEntity(venueRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연장 정보가 존재하지 않습니다."))); 
    }

    /**
     * 특정 공연장의 활성화된 좌석맵 목록 조회
     * @param id 공연장 ID
     * @param p 페이징 정보
     * @return 페이징된 좌석맵 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<VenueSeatMapDto> getSeatMapsByVenue(Long id, Pageable p) { 
        return seatMapRepository.findActiveByVenueId(id, p).map(VenueSeatMapDto::fromEntity); 
    }

    /**
     * 특정 공연장에서 개최되는 공개된 공연 목록 조회
     * @param id 공연장 ID
     * @param p 페이징 정보
     * @return 페이징된 공연 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<VenueConcertListDto> getConcertsByVenue(Long id, Pageable p) { 
        return concertRepository.findBySeatMapVenueIdAndStatus(id, ConcertStatus.AVAILABLE, p)
                .map(VenueConcertListDto::fromEntity); 
    }

    /**
     * 현재 위치 기반 반경 내 공연장 조회
     * @param lat 위도
     * @param lon 경도
     * @param r 반경(km)
     * @param p 페이징 정보
     * @return 거리 정보가 포함된 공연장 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<VenueNearbyResDto> findNearby(Double lat, Double lon, Double r, Pageable p) { 
        return venueRepository.findNearbyVenues(lat, lon, r, p)
                .map(row -> VenueNearbyResDto.from((Venue) row[0], (Double) row[1])); 
    }

    /* ******************* ADMIN ******************* */

    /**
     * 신규 공연장 등록 (주소 중복 확인 후 필요시 신규 주소 생성)
     * @param reqDto 등록 요청 정보
     * @return 생성된 공연장 결과 DTO
     */
    public VenueCreateResDto save(VenueCreateReqDto reqDto) {
        if (reqDto.getVenueAddressReqDto() == null) throw new IllegalArgumentException("공연장 주소 정보가 필수입니다.");
        
        // 동일 주소 존재 확인 후 재사용 또는 생성
        VenueAddress address = venueAddressRepositoy.findByFormattedAddress(reqDto.getVenueAddressReqDto().getFormattedAddress())
                .orElseGet(()-> venueAddressRepositoy.save(reqDto.getVenueAddressReqDto().toEntity()));
        
        Venue venue = venueRepository.save(reqDto.toEntity(VenueStatus.ACTIVE, address));
        return VenueCreateResDto.fromEntity(venue);
    }

    /**
     * 공연장 정보 및 주소 수정
     * @param id 공연장 ID
     * @param dto 수정 요청 정보
     */
    public void update(Long id, VenueUpdateDto dto) {
        Venue v = venueRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("공연장 정보가 존재하지 않습니다."));
        
        VenueAddress addr = dto.getVenueAddressReqDto() != null ? 
            venueAddressRepositoy.findByFormattedAddress(dto.getVenueAddressReqDto().getFormattedAddress())
                .orElseGet(()-> venueAddressRepositoy.save(dto.getVenueAddressReqDto().toEntity())) 
            : v.getVenueAddress();
            
        v.updateVenue(dto, addr);
    }

    /**
     * 특정 공연장의 모든 좌석맵 목록 조회 (상태 무관 - 관리자용)
     * @param id 공연장 ID
     * @param p 페이징 정보
     * @return 전체 좌석맵 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<VenueSeatMapDto> getAllSeatMapsByVenueForAdmin(Long id, Pageable p) {
        return seatMapRepository.findAllByVenueId(id, p).map(VenueSeatMapDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<VenueConcertListDto> getAllConcertsByVenue(Long id, Pageable p) {
        return concertRepository.findBySeatMapVenueId(id, p)
                .map(VenueConcertListDto::fromEntity);
    }

    /* ******************* ORGANIZER ******************* */

    /**
     * 공연 개최가 가능한 공연장 목록 조회
     * @param p 페이징 정보
     * @param dto 필터링 조건
     * @return 주최자용 공연장 목록 DTO
     */
    @Transactional(readOnly = true)
    public Page<OrganizerVenueListDto> getVenuesForConcert(Pageable p, OrganizerVenueListDto dto) { 
        VenueStatus status = dto.getStatus() != null ? dto.getStatus() : VenueStatus.ACTIVE;
        return venueRepository.findAllForVenues(status, p)
                .map(v -> OrganizerVenueListDto.fromEntity(v, this)); 
    }

    /**
     * 공연장의 공개된 좌석 배치도 개수 조회
     * @param id 공연장 ID
     * @return 배치도 개수
     */
    @Transactional(readOnly = true)
    public long getAvailableSeatMapCount(Long id) { 
        return seatMapRepository.countByVenueIdAndStatus(id, SeatMapStatus.PUBLISHED); 
    }

    /* ******************* PRIVATE UTILS ******************* */

    /**
     * 특정 배치도의 총 수용 가능 인원(좌석 수) 계산
     * @param seatMapId 좌석맵 ID
     * @return 총 좌석 수
     */
    @Transactional(readOnly = true)
    public Long calculateTotalCapacity(Long seatMapId) { 
        return (long) seatDefinitionRepository.findBySeatMapId(seatMapId).size(); 
    }
}
