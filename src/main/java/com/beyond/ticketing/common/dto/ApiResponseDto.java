package com.beyond.ticketing.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.OffsetDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponseDto<T> {
    private boolean success;
    private T data;
    private CommonErrorDto error;
    private Meta meta;

    public static <T> ApiResponseDto<T> ok(T data) {
        return ApiResponseDto.<T>builder()
                .success(true)
                .data(data)
                .meta(Meta.now())
                .build();
    }

    public static ApiResponseDto<Void> fail(CommonErrorDto error) {
        return ApiResponseDto.<Void>builder()
                .success(false)
                .error(error)
                .meta(Meta.now())
                .build();
    }

    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Builder
    public static class Meta {
        private String timestamp;
        public static Meta now() {
            return Meta.builder().timestamp(OffsetDateTime.now().toString()).build();
        }
    }
}