package com.beyond.ticketing.payment.dtos;
import com.beyond.ticketing.payment.domain.OrderStatus;
import com.beyond.ticketing.payment.domain.Ordering;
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
    private Long amount;
    private List<OrderSeatDetailDto> seatDetails;
    private String uuid;
    private String scheduleDate;
    private String concertName;
    private OrderStatus status;
}
