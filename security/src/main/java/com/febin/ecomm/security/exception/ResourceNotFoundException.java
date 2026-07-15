package com.febin.ecomm.security.exception;

/**
 * Thrown when a requested resource (user, product, order, ...) is not found.
 * Mapped to HTTP 404 by GlobalExceptionHandler.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
