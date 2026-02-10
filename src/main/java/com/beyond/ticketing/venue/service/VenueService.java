package com.beyond.ticketing.venue.service;

import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.domain.VenueStatus;
import com.beyond.ticketing.venue.dto.*;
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

    @Autowired
    public VenueService(VenueRepository venueRepository) {
        this.venueRepository = venueRepository;
    }

    //공연장 등록
    public VenueCreateResDto createVenue(VenueCreateReqDto reqDto) {

        if (reqDto.getVenueAddressReqDto() == null) {
            throw new IllegalArgumentException("공연장 주소는 필수입니다.");
        }

        // Venue & VenueAddress 데이터 생성
        Venue venue = reqDto.toEntity(VenueStatus.ACTIVE);

        // Venue & VenueAddress 저장 (cascade) 후 Dto로 리턴
        return VenueCreateResDto.fromEntity(venueRepository.save(venue));
    }
    //공연장 전체 검색(이름, 주소)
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
        return venueList.map(v-> VenueListDto.fromEntity(v));
    }

    //공연장 상세 검색
    @Transactional(readOnly = true)
    public VenueDetailDto findById(Long venueId){
        Venue venue = venueRepository.findById(venueId).orElseThrow(()->new EntityNotFoundException("공연장 정보가 존재하지 않습니다."));
        return VenueDetailDto.fromEntity(venue);
    }

    @Transactional
    public VenueDetailDto updateVenue(Long venueId, VenueUpdateDto dto) {
        Venue venue = venueRepository.findById(venueId).orElseThrow(() -> new IllegalArgumentException("공연장 정보가 존재하지 않습니다."));
        venue.updateVenue(dto);
        return VenueDetailDto.fromEntity(venue);
    }

}
