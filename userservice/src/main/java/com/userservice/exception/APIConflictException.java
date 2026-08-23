package com.userservice.exception;

public class APIConflictException extends RuntimeException {
    public APIConflictException(String message) {
        super(message);
    }
}
