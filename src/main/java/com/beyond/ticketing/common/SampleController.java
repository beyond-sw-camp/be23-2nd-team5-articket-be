package com.beyond.ticketing.common;

import com.beyond.ticketing.common.dto.ApiResponseDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SampleController {
    @GetMapping("/health")
    public ApiResponseDto<?> health() {
        return ApiResponseDto.ok(new Object() { public final String status = "UP"; });
    }
}
