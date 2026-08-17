package com.embl.exception;

import org.springframework.http.HttpStatus;

public class ArticlesUnavailableException extends RuntimeException {

    private final HttpStatus status;

    public ArticlesUnavailableException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
