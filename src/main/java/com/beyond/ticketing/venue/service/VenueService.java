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
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class VenueService {

    private final VenueRepository venueRepository;
    private final VenueAddressRepositoy venueAddressRepositoy;
    private final SeatMapRepository seatMapRepository;
    private final ConcertRepository concertRepository;
    private final SeatDefinitionRepository seatDefinitionRepository;

    @Autowired
    public VenueService(VenueRepository venueRepository, VenueAddressRepositoy venueAddressRepositoy, SeatMapRepository seatMapRepository, ConcertRepository concertRepository, SeatDefinitionRepository seatDefinitionRepository) {
        this.venueRepository = venueRepository;
        this.venueAddressRepositoy = venueAddressRepositoy;
        this.seatMapRepository = seatMapRepository;
        this.concertRepository = concertRepository;
        this.seatDefinitionRepository = seatDefinitionRepository;
    }

    /**
     * 공연장 등록
     * 동일 주소 확인후 동일하면 기존 주소 사용, 없으면 insert
     */
    public VenueCreateResDto save(VenueCreateReqDto reqDto) {

        if (reqDto.getVenueAddressReqDto() == null) {
            throw new IllegalArgumentException("공연장 주소는 필수입니다.");
        }

        // 동일 공연장 중복 체크 (이름 + 상세주소 + 공통주소)
        boolean isExistVenue = venueRepository.existsByNameAndAddressDetailAndVenueAddress_FormattedAddress
                (reqDto.getName(), reqDto.getAddressDetail(), reqDto.getVenueAddressReqDto().getFormattedAddress());
        if (isExistVenue) {
            throw new IllegalArgumentException("이미 등록된 공연장입니다.");
        }

        /**
         * 동일 주소 있으면 → 기존 VenueAddress 반환
         * 없으면 → 새로 INSERT 후 반환
          */
        VenueAddress venueAddress = findAddressOrCreateAddress(reqDto.getVenueAddressReqDto());
        // Venue 데이터 생성
        Venue venue = reqDto.toEntity(VenueStatus.ACTIVE, venueAddress);  // 주입

        // Venue 저장후 Dto로 리턴
        return VenueCreateResDto.fromEntity(venueRepository.save(venue));
    }

    // 공연장 전체 검색(이름, 주소)
    @Transactional(readOnly = true)
    public Page<VenueListDto> findAll(Pageable pageable, VenueSearchDto searchDto){
        Specification<Venue> specification = new Specification<Venue>() {
            @Override
            public Predicate toPredicate(Root<Venue> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicateList = new ArrayList<>();
                if(searchDto.getName() != null){
                    predicateList.add(criteriaBuilder.like(root.get("name"), "%" + searchDto.getName()+"%"));
                }
                if(searchDto.getAddress() != null){
                    predicateList.add(criteriaBuilder.like(root.get("venueAddress").get("formattedAddress"), "%" + searchDto.getAddress()+"%"));
                }
                Predicate[] predicateArr = new Predicate[predicateList.size()];
                for(int i=0; i < predicateArr.length; i++){
                    predicateArr[i] = predicateList.get(i);
                }
                Predicate predicate = criteriaBuilder.and(predicateArr);
                return predicate;
            }
        };
        Page<Venue> venueList = venueRepository.findAll(specification, pageable);
        return venueList.map(v -> VenueListDto.fromEntity(v, seatMapRepository.countByVenueId(v.getId())));
    }

    // 공연장 상세 검색
    @Transactional(readOnly = true)
    public VenueDetailDto findById(Long venueId){
        Venue venue = venueRepository.findById(venueId).orElseThrow(()->new EntityNotFoundException("공연장 정보가 존재하지 않습니다."));
        return VenueDetailDto.fromEntity(venue);
    }

    // 공연장 수정 (주소 포함)
    @Transactional
    public void update(Long venueId, VenueUpdateDto dto) {
        Venue venue = venueRepository.findById(venueId).orElseThrow(() -> new IllegalArgumentException("공연장 정보가 존재하지 않습니다."));

        /**
         * 주소 변경 한다면 동일 주소 존재 여부 확인
         * 주소 변경 안한다면 주소는 그대로 (공연장 이름,상태면 변경)
          */
        VenueAddress venueAddress;
        if(dto.getVenueAddressReqDto() != null){
            venueAddress = findAddressOrCreateAddress(dto.getVenueAddressReqDto());
        }else{
            venueAddress = venue.getVenueAddress();
        }
        venue.updateVenue(dto, venueAddress);
    }

    /**
     * 공연장 주소 존재 여부 확인 메서드(동일 주소 존재 여부 확인)
     * ※ 주의점 : 테스트시 VenueAddress의 formattedAddress이 변경되어야 주소 수정되면서 주소 데이터 생성(DB에)
     *  (주소 API에서 오는 고유 식별값 == formattedAddress이므로)
     * orElseGet()으로 주소 존재여부 확인
     * 주소가 존재하면 → 그 주소 반환
     * 주소가 없으면 → 새로 저장하고 그걸 반환
     * 외부에서 호출 불가 private
     */
    private VenueAddress findAddressOrCreateAddress(VenueAddressReqDto dto) {
        VenueAddress venueAddress = venueAddressRepositoy.findByFormattedAddress(dto.getFormattedAddress())
                .orElseGet(()-> venueAddressRepositoy.save(dto.toEntity()));
        return venueAddress;
    }

    // 좌석맵 목록 (ACTIVE만)
    public Page<VenueSeatMapDto> getSeatMapsByVenue(Long venueId, Pageable pageable) {
        return seatMapRepository.findActiveByVenueId(venueId, pageable)
                .map(VenueSeatMapDto::fromEntity);
    }

    // 좌석맵 목록 (전체 상태 — 관리자용)
    public Page<VenueSeatMapDto> getAllSeatMapsByVenueForAdmin(Long venueId, Pageable pageable) {
        return seatMapRepository.findAllByVenueId(venueId, pageable)
                .map(VenueSeatMapDto::fromEntity);
    }

    // 공연 목록 (PUBLISHED만)
    public Page<VenueConcertListDto> getConcertsByVenue(Long venueId, Pageable pageable) {
        return concertRepository.findBySeatMapVenueIdAndStatus(venueId, ConcertStatus.valueOf("PUBLISHED"), pageable)
                .map(VenueConcertListDto::fromEntity);
    }

    // 공연 등록용 venue 목록 (ACTIVE + PUBLISHED concert 가능한 venue)
    public Page<OrganizerVenueListDto> getVenuesForConcert(Pageable pageable, OrganizerVenueListDto dto) {
        // dto에서 status만 추출 (null이면 ACTIVE로 기본값)
        VenueStatus status = dto.getStatus();
        if (status == null) {
            status = VenueStatus.ACTIVE;
        }

        Page<Venue> venues = venueRepository.findAllForVenues(status, pageable);

        return venues.map(venue -> OrganizerVenueListDto.fromEntity(venue, this));
    }

    public long getAvailableSeatMapCount(Long venueId) {
        return seatMapRepository.countByVenueIdAndStatus(venueId, SeatMapStatus.PUBLISHED);
    }

    // 근처 공연장
    public Page<VenueNearbyResDto> findNearby(Double latitude, Double longitude, Double radiusKm, Pageable pageable) {
        Page<Object[]> results = venueRepository.findNearbyVenues(latitude, longitude, radiusKm, pageable);
        return results.map(row -> {
            Venue venue = (Venue) row[0];
            Double distance = (Double) row[1];
            return VenueNearbyResDto.from(venue, distance);
        });
    }


    /**
     * 배치도(SeatMap)의 총 수용 인원 계산
     * 좌석 정의(SeatDefinition) 데이터를 전체 확인하여 합산
     */
    public Long calculateTotalCapacity(Long seatMapId) {
        return (long) seatDefinitionRepository.findBySeatMapId(seatMapId).size();
    }
}
