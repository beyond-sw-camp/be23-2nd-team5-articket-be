package com.beyond.ticketing.seat.factory;

import com.beyond.ticketing.seat.domain.Grade;
import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory 패턴
 * 단일 책임을 위해 좌석 생성 로직을 Factory에 집중
 * 재사용 가능 (다양한 생성 패턴 지원 가능)
 * 테스트 용이 (Factory만 독립적으로 테스트 가능)
 * 확장성 용이 (나중에 불규칙한 좌석 배치, CSV 임포트 등 추가 가능)
 */

@Component
public class SeatDefinitionFactory {

    /**
     * 섹션 정보를 기반으로 좌석 정의 리스트를 생성
     */
    public List<SeatDefinition> createSeatDefinitions(SeatSection section, int totalRows, int seatsPerRow, Grade initialGrade) {

        List<SeatDefinition> seatDefinitions = new ArrayList<>();

        for (int row = 1; row <= totalRows; row++) {
            for (int seat = 1; seat <= seatsPerRow; seat++) {
                seatDefinitions.add(createSingleSeatDefinition(section, row, seat, initialGrade));
            }
        }

        return seatDefinitions;
    }

    /**
     * 단일 좌석 정의 생성
     */
    private SeatDefinition createSingleSeatDefinition(SeatSection section, int rowNo, int seatNo, Grade grade) {

        return SeatDefinition.builder()
                .rowNo(rowNo)
                .seatNo(seatNo)
                .gradeDefault(grade)
                .seatSection(section)
                .build();
    }

    /**
     * 특정 열 범위의 좌석만 생성 (부분 생성용)
     */
    public List<SeatDefinition> createSeatDefinitionsForRowRange(SeatSection section, int startRow, int endRow, int seatsPerRow, Grade initialGrade) {

        List<SeatDefinition> seatDefinitions = new ArrayList<>();

        for (int row = startRow; row <= endRow; row++) {
            for (int seat = 1; seat <= seatsPerRow; seat++) {
                seatDefinitions.add(createSingleSeatDefinition(section, row, seat, initialGrade));
            }
        }

        return seatDefinitions;
    }
}