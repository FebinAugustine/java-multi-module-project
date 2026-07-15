package com.febin.ecomm.security.exception;

/**
 * Thrown when authentication fails (e.g. bad email/password on login).
 * Mapped to HTTP 401 by GlobalExceptionHandler.
 */
public class AuthorizationRoleNotMatch extends RuntimeException {
    public AuthorizationRoleNotMatch(String message) {
        super(message);
    }
}
