package com.pfd.exception;

public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}
