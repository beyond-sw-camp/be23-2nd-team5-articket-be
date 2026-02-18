package com.beyond.ticketing.payment.dtos;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.payment.domain.Payment;
import com.beyond.ticketing.seat.domain.Seat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentCreateDto {
    private Long amount;
    private Long seatId;

    public Payment toEntity(Seat seat, Member member) {
        return Payment.builder()
                .amount(amount)
                .seat(seat)
                .member(member)
                .build();
    }
}
