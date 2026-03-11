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
    // 어떤 공연의 주문인지 구분하기 위한 공연 ID
    private Long concertId;
    // 어떤 회차의 주문인지 구분하기 위한 회차 ID
    // 좌석 인사이트(좌석맵 보기) 화면 이동 시 필요
    private Long scheduleId;
    private Long amount;
    // 주문에 포함된 좌석 목록
    private List<OrderSeatDetailDto> seatDetails;
    private String scheduleDate;
    private String concertName;
    private String venueName;
    private OrderStatus status;
    private String concertUrl;
    private String createdAt;
    private String paymentId;
}
