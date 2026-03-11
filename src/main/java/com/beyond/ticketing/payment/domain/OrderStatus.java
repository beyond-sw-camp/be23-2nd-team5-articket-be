package com.beyond.ticketing.payment.domain;

public enum OrderStatus {
    /**
     * 주문은 생성됐지만 아직 결제가 끝나지 않은 상태
     * 좌석 선점 직후, 결제 진행 중 같은 단계
     */
    PENDING,

    /**
     * 전체 좌석이 정상 결제된 상태
     * 실제 매출로 인정되고, 좌석도 점유된 상태
     */
    PAID,

    /**
     * 일부 좌석이 환불된 상태
     * 아직 주문 안에 유효한 좌석이 남아 있음
     */
    REFUNDED, // 부분 취소

    /**
     * 주문의 모든 좌석이 취소/환불된 상태
     * 사실상 전체 취소 완료
     */
    CANCELED // 전체 취소
}
