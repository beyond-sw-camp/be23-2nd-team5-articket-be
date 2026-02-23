package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.dtos.ConcertScheduleDetailDto;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.repository.SeatRepository;
import com.beyond.ticketing.venue.domain.Venue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConcertScheduleService {
    private final ConcertScheduleRepository concertScheduleRepository;
    private final SeatRepository seatRepository;

    public ConcertScheduleDetailDto getScheduleDetail(Long scheduleId) {
        ConcertSchedule schedule = concertScheduleRepository.findDetailById(scheduleId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회차입니다."));

        Concert concert = schedule.getConcert();
        SeatMap seatMap = concert.getSeatMap();
        Venue venue = seatMap.getVenue();
        List<SeatSection> seatSections = seatMap.getSectionList();
        List<Seat> seats = seatRepository.findByScheduleId(scheduleId);

        return ConcertScheduleDetailDto.builder()
                .id(schedule.getId())
                .playTime(schedule.getPlayTime())
                .bookingStart(schedule.getBookingStart())
                .bookingEnd(schedule.getBookingEnd())
                .status(schedule.getStatus())
                .concertThumbImgUrl(schedule.getConcertThumbImgUrl())
                .concertDetailImgUrls(schedule.getConcertDetailImgUrls())
                .createdAt(schedule.getCreatedAt())
                .updatedAt(schedule.getUpdatedAt())
                // 연관 정보
                .concertId(concert.getId())
                .concertTitle(concert.getTitle())
                .venueName(venue.getName())
                // 판매 현황
                // 판매 현황
                .totalSeats(seatSections.stream()
                        .mapToInt(SeatSection::getTotalSeats).sum())
                .reservedSeats((int) seats.stream().filter(Seat::isReserved).count())
                .availableSeats(seats.size() - (int) seats.stream().filter(Seat::isReserved).count())
                .bookingRate(calculateBookingRate(seats))
                // 가격 정보
                .minPrice(seats.stream()
                        .filter(s -> !s.isReserved())
                        .mapToLong(Seat::getPrice)
                        .min()
                        .orElse(0))
                .maxPrice(seats.stream()
                        .filter(s -> !s.isReserved())
                        .mapToLong(Seat::getPrice)
                        .max()
                        .orElse(0))
                .build();
    }

    private double calculateBookingRate(List<Seat> seats) {
        if (seats.isEmpty()) return 0.0;
        long reservedCount = seats.stream().filter(Seat::isReserved).count();
        return Math.round((reservedCount * 100.0 / seats.size()) * 10) / 10.0;
    }
}
