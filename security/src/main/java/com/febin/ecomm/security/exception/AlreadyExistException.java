package com.febin.ecomm.security.exception;

import java.io.Serial;

public class AlreadyExistException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public AlreadyExistException() {
    }

    public AlreadyExistException(String message) {
        super(message);
    }
}
