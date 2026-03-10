package com.beyond.ticketing.common.dto;

import com.beyond.ticketing.member.domain.DuplicateSocialEmailException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class CommonExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponseDto<Void>> methodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(400)
                .code("INVALID_PARAMETER_TYPE")
                .error_message(String.format("파라미터 '%s'의 형식이 잘못되었습니다. (입력값: '%s')", e.getName(), e.getValue()))
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponseDto<Void>> illegalStateException(IllegalStateException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(400)
                .code("COMMON_BAD_REQUEST")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(DuplicateSocialEmailException.class)
    public ResponseEntity<ApiResponseDto<Void>> duplicateSocialEmailException(DuplicateSocialEmailException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(409)
                .code("DUPLICATE_SOCIAL_EMAIL")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponseDto<Void>> illegalArgumentException(IllegalArgumentException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(400)
                .code("COMMON_BAD_REQUEST")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponseDto<Void>> methodArgumentNotValidException(MethodArgumentNotValidException e) {
        e.printStackTrace();

        List<CommonErrorDto.FieldErrorDto> details = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> CommonErrorDto.FieldErrorDto.builder()
                        .field(fe.getField())
                        .reason(fe.getDefaultMessage())
                        .build())
                .toList();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(400)
                .code("VALIDATION_FAILED")
                .error_message("요청 값 검증에 실패했습니다.")
                .details(details)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(NoSuchMethodException.class)
    public ResponseEntity<ApiResponseDto<Void>> noSuchMethodException(NoSuchMethodException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(404)
                .code("COMMON_NOT_FOUND")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiResponseDto<Void>> entityNotFoundException(EntityNotFoundException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(404)
                .code("COMMON_NOT_FOUND")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ApiResponseDto<Void>> authorizationDeniedException(AuthorizationDeniedException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(403)
                .code("AUTH_FORBIDDEN")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ApiResponseDto<Void>> HttpClientErrorException(HttpClientErrorException e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(409)
                .code("CONFLICT")
                .error_message(e.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponseDto.fail(dto));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponseDto<Void>> exception(Exception e) {
        e.printStackTrace();

        CommonErrorDto dto = CommonErrorDto.builder()
                .status_code(500)
                .code("INTERNAL_SERVER_ERROR")
                .error_message("서버 오류가 발생했습니다.")
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponseDto.fail(dto));
    }
}