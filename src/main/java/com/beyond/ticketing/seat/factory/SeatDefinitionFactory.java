package com.beyond.ticketing.seat.factory;

import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatSection;
import com.beyond.ticketing.seat.dto.seatSectionDto.SeatSectionCreateDto;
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
     * rules가 있으면 규칙 기반 생성, 없으면 전체 좌석을 initialGrade로 생성
     */
    public List<SeatDefinition> createSeatDefinitions(
            SeatSection section,
            int totalRows,
            int seatsPerRow,
            String initialGrade,
            List<SeatSectionCreateDto.SeatRule> rules) {

        // rules가 있으면 규칙 기반 생성
        if (rules != null && !rules.isEmpty()) {
            return createSeatDefinitionsByRules(section, totalRows, seatsPerRow, initialGrade, rules);
        }

        // rules가 없으면 전체 좌석을 initialGrade로 생성 (기본 동작)
        List<SeatDefinition> seatDefinitions = new ArrayList<>();
        for (int row = 1; row <= totalRows; row++) {
            for (int seat = 1; seat <= seatsPerRow; seat++) {
                seatDefinitions.add(createSingleSeatDefinition(section, row, seat, initialGrade, true));
            }
        }
        return seatDefinitions;
    }

    /**
     * 규칙 기반 좌석 생성
     * 전체 좌석(totalRows x seatsPerRow)을 순회하며:
     *   - 매칭 rule이 있으면 rule의 grade/visible 적용
     *   - 매칭 rule이 없으면 initialGrade + visible=true 로 생성
     */
    private List<SeatDefinition> createSeatDefinitionsByRules(
            SeatSection section,
            int totalRows,
            int seatsPerRow,
            String initialGrade,
            List<SeatSectionCreateDto.SeatRule> rules) {

        List<SeatDefinition> seatDefinitions = new ArrayList<>();

        for (int row = 1; row <= totalRows; row++) {
            for (int col = 1; col <= seatsPerRow; col++) {
                SeatSectionCreateDto.SeatRule rule = findMatchingRule(rules, row, col, totalRows, seatsPerRow);

                String grade;
                Boolean visible;
                if (rule != null) {
                    grade = (rule.getGrade() == null || rule.getGrade().trim().isEmpty()) ? initialGrade : rule.getGrade();
                    visible = rule.getVisible() != null ? rule.getVisible() : true;
                } else {
                    grade = initialGrade;
                    visible = true;
                }

                seatDefinitions.add(createSingleSeatDefinition(section, row, col, grade, visible));
            }
        }

        return seatDefinitions;
    }

    /**
     * 특정 (row, col)에 매칭되는 첫 번째 규칙 반환 (없으면 null)
     * 동일 좌석에 여러 rule이 겹치면 첫 번째 rule이 우선 적용됨
     */
    private SeatSectionCreateDto.SeatRule findMatchingRule(
            List<SeatSectionCreateDto.SeatRule> rules,
            int row, int col, int totalRows, int seatsPerRow) {

        for (SeatSectionCreateDto.SeatRule rule : rules) {
            int[] rowRange = parseRange(rule.getRows(), totalRows);
            int[] colRange = parseRange(rule.getCols(), seatsPerRow);

            if (rowRange == null || colRange == null) continue;

            if (row >= rowRange[0] && row <= rowRange[1] &&
                col >= colRange[0] && col <= colRange[1]) {
                return rule;
            }
        }
        return null;
    }

    /**
     * 범위 문자열 파싱 (예: "1-5" → [1, 5])
     * max: 최대값 (범위 체크용)
     */
    private int[] parseRange(String rangeStr, int max) {
        if (rangeStr == null || rangeStr.trim().isEmpty()) {
            return null;
        }

        try {
            String[] parts = rangeStr.trim().split("-");
            int start, end;

            if (parts.length == 1) {
                // 단일 숫자 (예: "1" → [1, 1])
                start = Integer.parseInt(parts[0].trim());
                end = start;
            } else if (parts.length == 2) {
                // 범위 (예: "1-5" → [1, 5])
                start = Integer.parseInt(parts[0].trim());
                end = Integer.parseInt(parts[1].trim());
            } else {
                return null;
            }

            // 범위 체크
            if (start < 1 || end < 1 || start > max || end > max || start > end) {
                return null;
            }

            return new int[]{start, end};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 단일 좌석 정의 생성
     * isVisible: 생성 시 항상 true (실제 좌석), 레이아웃 에디터에서 통로(false)로 변경 가능
     */
    private SeatDefinition createSingleSeatDefinition(
            SeatSection section,
            int rowNo,
            int seatNo,
            String grade,
            Boolean isVisible) {

        return SeatDefinition.builder()
                .rowNo(rowNo)
                .seatNo(seatNo)
                .gradeDefault(grade)
                .seatSection(section)
                .isVisible(isVisible != null ? isVisible : true)
                .build();
    }

    /**
     * 특정 열 범위의 좌석만 생성 (부분 생성용 - 호환성 유지)
     */
    public List<SeatDefinition> createSeatDefinitionsForRowRange(
            SeatSection section,
            int startRow,
            int endRow,
            int seatsPerRow,
            String initialGrade) {

        List<SeatDefinition> seatDefinitions = new ArrayList<>();

        for (int row = startRow; row <= endRow; row++) {
            for (int seat = 1; seat <= seatsPerRow; seat++) {
                seatDefinitions.add(createSingleSeatDefinition(section, row, seat, initialGrade, true));
            }
        }

        return seatDefinitions;
    }
}
