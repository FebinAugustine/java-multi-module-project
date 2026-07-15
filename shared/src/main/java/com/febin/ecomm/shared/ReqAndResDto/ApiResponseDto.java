package com.febin.ecomm.shared.ReqAndResDto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Unified response envelope for all auth endpoints (success and error).
 * Frontend can always expect this single shape:
 *   - status:   HTTP status code
 *   - error:    error reason phrase (null on success)
 *   - message:  human-readable message
 *   - body:     the actual payload (null on error)
 *   - timestamp: when the response was generated
 */
@Setter
@Getter
public class ApiResponseDto<T> {
    private int status;
    private String error;
    private String message;
    private T body;
    private LocalDateTime timestamp;

    public ApiResponseDto() {
    }

    public ApiResponseDto(int status, String error, String message, T body, LocalDateTime timestamp) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.body = body;
        this.timestamp = timestamp;
    }

    public static <T> ApiResponseDto<T> success(T body) {
        return new ApiResponseDto<>(200, null, "Success", body, LocalDateTime.now());
    }

    public static <T> ApiResponseDto<T> success(T body, String message) {
        return new ApiResponseDto<>(200, null, message, body, LocalDateTime.now());
    }

    public static <T> ApiResponseDto<T> error(int status, String error, String message) {
        return new ApiResponseDto<>(status, error, message, null, LocalDateTime.now());
    }

}
