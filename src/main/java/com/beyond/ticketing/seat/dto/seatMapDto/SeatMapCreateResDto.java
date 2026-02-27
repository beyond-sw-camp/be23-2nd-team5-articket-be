package com.beyond.ticketing.seat.dto.seatMapDto;

import com.beyond.ticketing.seat.domain.SeatMap;
import com.beyond.ticketing.seat.domain.SeatMapStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
//좌석 배치도 생성 후 결과 응답 DTO
public class SeatMapCreateResDto {
    private Long id;
    private String name;
    private Long version;
    private SeatMapStatus seatMapStatus;
    private Long venueId;
    private String thumbnailUrl;

    // 스테이지(무대) 위치 정보 - 하위 호환용 단일 stage
    private Double stageX;
    private Double stageY;
    private Double stageWidth;
    private Double stageHeight;
    private Double stageRotation;

    // 여러 무대(stage) JSON 배열 - 다중 stage 지원
    private String stageListJson;

    public static SeatMapCreateResDto fromEntity(SeatMap seatMap){
        return SeatMapCreateResDto.builder()
                .id(seatMap.getId())
                .name(seatMap.getName())
                .version(seatMap.getVersion())
                .seatMapStatus(seatMap.getSeatMapStatus())
                .venueId(seatMap.getVenue().getId())
                .thumbnailUrl(seatMap.getThumbnailUrl())
                .stageX(seatMap.getStageX())
                .stageY(seatMap.getStageY())
                .stageWidth(seatMap.getStageWidth())
                .stageHeight(seatMap.getStageHeight())
                .stageRotation(seatMap.getStageRotation())
                .stageListJson(seatMap.getStageListJson())
                .build();
    }
}
