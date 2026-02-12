package com.beyond.ticketing.seat.service;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import com.beyond.ticketing.seat.dto.SeatMapCreateReqDto;
import com.beyond.ticketing.seat.dto.SeatMapCreateResDto;
import com.beyond.ticketing.seat.dto.SeatMapUpdateDto;
import com.beyond.ticketing.seat.repository.SeatMapRepository;
import com.beyond.ticketing.venue.domain.Venue;
import com.beyond.ticketing.venue.repository.VenueRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SeatMapService {

    private final SeatMapRepository seatMapRepository;
    private final VenueRepository venueRepository;

    @Autowired
    public SeatMapService(SeatMapRepository seatMapRepository, VenueRepository venueRepository) {
        this.seatMapRepository = seatMapRepository;
        this.venueRepository = venueRepository;
    }

    public SeatMapCreateResDto save(SeatMapCreateReqDto reqDto){
        Venue venue = venueRepository.findById(reqDto.getVenueId()).orElseThrow(()->new EntityNotFoundException("존재하지 않는 공연장입니다."));

        // 생성하려는 배치도 이름의 최대 버전 번호 조회
        Integer maxVersion = seatMapRepository.
                findMaxVersionByVenueIdAndName(reqDto.getVenueId(), reqDto.getName());
        // 생성하려는 배치도 이름, 같은 이름이 없다면 1, 같은 이름의 버전이 있다면 (최대버전번호 + 1)
        int newVersion = (maxVersion == null) ? 1 : maxVersion + 1;
        // 배치도 생성
        SeatMap seatMap = reqDto.toEntity(venue, newVersion);
        seatMapRepository.save(seatMap);
        return SeatMapCreateResDto.fromEntity(seatMap);
    }

    public void updateName(Long id, SeatMapUpdateDto dto){
        SeatMap seatMap = seatMapRepository.findById(id)
                .orElseThrow(()->new EntityNotFoundException("존재하지 않는 배치도 입니다."));
        seatMap.updateName(dto);
    }

    public void updateStatus(Long id, SeatMapStatus status) {
        SeatMap seatMap = seatMapRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배치도 입니다."));
        seatMap.updateStatus(status);
    }
}
