package com.beyond.ticketing.payment.dtos;

import com.beyond.ticketing.payment.domain.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderDto {
    private Long id;

    // 리포트 상세/좌석맵 보기 연결용
    private Long concertId; // 어떤 공연의 주문인지 구분하기 위한 공연 ID
    private Long scheduleId; // 어떤 회차의 주문인지 구분하기 위한 회차 ID

    // 구매자 정보
    private Long memberId;
    private String memberName;

    // 주문에 포함된 좌석 목록
    private List<OrderSeatDetailDto> seatDetails;
    private Long amount;
    private String scheduleDate;
    private String concertName;
    private String venueName;
    private OrderStatus status;
    private String concertUrl;
    // 주문 생성 시각
    private String createdAt;

    /**
     * 취소/환불 처리 시각
     * 규칙:
     * PAID: null
     * CANCELED / REFUNDED: 마지막 취소/환불 완료 시각
     * 프론트에서는 상태가 취소/환불일 때만 이 값을 보여줌
     */
    private String processedAt;
    private String paymentId;
}
