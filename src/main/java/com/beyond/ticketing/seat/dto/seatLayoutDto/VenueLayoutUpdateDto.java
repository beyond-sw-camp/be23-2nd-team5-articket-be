package com.beyond.ticketing.seat.dto.seatLayoutDto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
// 전체 도화지 (여러 구역을 담음)
public class VenueLayoutUpdateDto {
    // 여러 구역의 정보를 담는 리스트
    private List<SectionLayoutDto> sections;

    // 스테이지 정보
    private Double stageX;
    private Double stageY;
    private Double stageWidth;
    private Double stageHeight;
    private Double stageRotation;

    // 여러 무대(stage) 목록 - 다중 stage 지원
    private List<StageItemDto> stages;

    // 썸네일 이미지 데이터
    private String thumbnailUrl;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StageItemDto {
        private Double x;
        private Double y;
        private Double width;
        private Double height;
        private Double rotation;
        private String name;
    }
}