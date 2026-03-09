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
    private Long concertId;
    private Long amount;
    private List<OrderSeatDetailDto> seatDetails;
    private String scheduleDate;
    private String concertName;
    private String venueName;
    private OrderStatus status;
    private String concertUrl;
    private String createdAt;
    private String paymentId;
}
