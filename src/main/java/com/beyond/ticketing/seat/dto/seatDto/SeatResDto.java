package com.beyond.ticketing.seat.dto.seatDto;

import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class SeatResDto {

    private Long seatId;
    private String sectionName;
    private Integer rowNo;         // 예: 1 (열)
    private Integer seatNo;        // 예: 15 (번)
    private String grade;
    private Long price;
    private SeatStatus status;

    public static SeatResDto fromEntity(Seat seat) {
        return SeatResDto.builder()
                .seatId(seat.getId())
                .sectionName(seat.getSeatDefinition().getSeatSection().getName())
                .rowNo(seat.getSeatDefinition().getRowNo())
                .seatNo(seat.getSeatDefinition().getSeatNo())
                .grade(seat.getSeatDefinition().getGradeDefault()) // 관리자가 정해둔 그 등급 명칭!
                .price(seat.getPrice()) // 주최자가 매핑해둔 실제 가격!
                .status(seat.getSeatStatus())
                .build();
    }
}

