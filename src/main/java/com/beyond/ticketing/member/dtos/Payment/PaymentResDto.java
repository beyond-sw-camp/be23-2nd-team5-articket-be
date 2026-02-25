package com.beyond.ticketing.member.dtos.Payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)//없는 필드는 자동무시
public class PaymentResDto {
    private Long orderId;
    private String paymentId;

}
