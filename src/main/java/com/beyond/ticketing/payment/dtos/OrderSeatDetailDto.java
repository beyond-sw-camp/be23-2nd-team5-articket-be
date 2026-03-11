package com.beyond.ticketing.payment.dtos;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.seat.domain.SeatDefinition;
import com.beyond.ticketing.seat.domain.SeatStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderSeatDetailDto {
    private Long id;
    private Long price;
    private Long version;
    private String seatDefName;
    private SeatStatus status;
    private String ticketNumber;
    private String qrCodeUrl;
}
