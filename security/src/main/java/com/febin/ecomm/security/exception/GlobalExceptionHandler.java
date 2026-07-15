package com.febin.ecomm.security.exception;

import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.UnexpectedTypeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<ApiResponseDto<Object>> errorResponseFormat(HttpStatus status, String message) {
        ApiResponseDto<Object> body = ApiResponseDto.error(status.value(), status.getReasonPhrase(), message);
        return ResponseEntity.status(status).body(body);
    }

    // 1. Invalid Credentials -> 401 UNAUTHORIZED
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleInvalidCredentials(InvalidCredentialsException ex) {
        log.error("Invalid credentials attempt: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    // 2. Resource Not Found -> 404 NOT FOUND
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        log.error("Resource not found: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // 3. FIXED: Role Mismatch should strictly return a 403 FORBIDDEN, not a 404
    @ExceptionHandler(AuthorizationRoleNotMatch.class)
    public ResponseEntity<ApiResponseDto<Object>> handleAuthorizationRoleNotMatch(AuthorizationRoleNotMatch ex) {
        log.error("Authorization Role Mismatch Error: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // 4. Data Conflict / Already Exists -> 400 BAD REQUEST
    @ExceptionHandler(AlreadyExistException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleAlreadyExist(AlreadyExistException ex) {
        log.error("Data conflict exception: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // 5. Spring Security 6.x Specific Check -> 403 FORBIDDEN
    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleAuthorizationDenied(AuthorizationDeniedException ex) {
        log.error("Authorization denied (Spring Security 6): {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // 6. FIXED: Added standard Spring Security AccessDeniedException to catch method-level @PreAuthorize annotation failures
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleAccessDenied(AccessDeniedException ex) {
        log.error("Access denied via method protection: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.FORBIDDEN, "Access Denied: Insufficient operational privileges");
    }

    // 7. FIXED: Renamed to clear duplicate method name collision & mapped to 400 BAD REQUEST
    @ExceptionHandler(UnexpectedTypeException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleUnexpectedValidationType(UnexpectedTypeException ex) {
        log.error("Validation mapping error (UnexpectedType): {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.BAD_REQUEST, "Validation configuration error occurred");
    }

    // 8. Bad Request Parameters -> 400 BAD REQUEST
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponseDto<Object>> handleIllegalArgument(IllegalArgumentException ex) {
        log.error("Illegal argument provided: {}", ex.getMessage(), ex);
        return errorResponseFormat(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // 9. Request Param Constraint Violations -> 400 BAD REQUEST
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponseDto<Map<String, String>>> handleConstraintViolation(ConstraintViolationException ex) {
        log.error("Constraint violation intercepted: {}", ex.getMessage(), ex);

        Map<String, String> errors = new HashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String fieldName = violation.getPropertyPath().toString();
            String errorMessage = violation.getMessage();
            errors.put(fieldName, errorMessage);
        }

        ApiResponseDto<Map<String, String>> body = new ApiResponseDto<>(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Validation failed",
                errors,
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // 10. DTO Field Validation Exceptions -> 400 BAD REQUEST
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponseDto<Map<String, String>>> handleValidationErrors(MethodArgumentNotValidException ex) {
        log.error("DTO validation lifecycle failed: {}", ex.getMessage(), ex);

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        ApiResponseDto<Map<String, String>> body = new ApiResponseDto<>(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Validation failed",
                errors,
                LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    // 11. Catch-All Fallback Guardrail -> 500 INTERNAL SERVER ERROR
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponseDto<Object>> handleGeneric(Exception ex) {
        log.error("Unhandled root exception intercepted", ex);
        return errorResponseFormat(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred processing your request");
    }
}
