package com.beyond.ticketing.concert.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// 좌석맵 위에 그릴 최소 단위
public class OrganizerSeatMapSeatDto {
    // 실제 좌석 엔티티 ID
    private Long seatId;
    // 좌석 정의 ID
    private Long seatDefinitionId;
    // 화면 표시용 좌석 이름
    private String seatDefName;
    // 구역명
    private String sectionName;
    // 행 번호
    private Integer rowNo;
    // 열 번호(좌석 번호)
    private Integer seatNo;
    // 구역의 시작 위치
    // 프론트에서 section 단위 그룹을 만들 때 사용
    private Double sectionX;
    private Double sectionY;
    // 구역 회전값
    // 이 값이 있어야 회전된 구역을 정상 렌더링 가능
    private Double sectionRotation;
    // 구역 내부에서의 상대 좌표
    // 프론트에서는 section 그룹 내부 seat 위치로 사용
    private Double x;
    private Double y;
    // 좌석 상태 (AVAILABLE / SOLD / CANCELED)
    private String status;
    // 특정 주문 좌석인지 여부
    private boolean highlighted;
}