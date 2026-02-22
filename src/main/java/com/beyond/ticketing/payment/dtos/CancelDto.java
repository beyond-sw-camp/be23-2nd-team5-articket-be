package com.beyond.ticketing.payment.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CancelDto {
    private String paymentId;
    private Long amount;
    private List<Long> seatList;
    private String reason;
}
