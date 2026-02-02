package com.beyond.ticketing.common.dto;

import lombok.*;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class CommonErrorDto {
    private int status_code;
    private String code; // 프론트 분기용 (ex: VALIDATION_FAILED)
    private String error_message;

    // 검증 에러 있을 때만 채우기(없으면 null/빈리스트)
    private List<FieldErrorDto> details;

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    public static class FieldErrorDto {
        private String field;
        private String reason;
    }
}
