package com.beyond.ticketing.payment.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
/**
 * 취소 미리보기 응답 DTO
 * 프론트 화면에서 취소 전 보여줄
 * 원금, 수수료, 환불 예정 금액 정보
 */
public class CancelPreviewDto {
    private String paymentId;
    private Long originalAmount; // 취소 대상 좌석들의 원래 결제 금액 합계 , 수수료 차감 전 금액
    private Long cancellationFee; // 정책에 따라 계산된 취소 수수료
    private Long refundAmount; // 실제 환불 예정 금액 : originalAmount - cancellationFee
    private long daysUntilSchedule; // 공연일까지 남은 일수
    private boolean cancelable; // 취소 가능 여부
}
