package com.embl.exception;

import org.springframework.http.HttpStatus;

public class GrantsUnavailableException extends RuntimeException {

    private final HttpStatus status;

    public GrantsUnavailableException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
