package com.portal_management.exception;

public class RouterNotFoundException extends RuntimeException {
    public RouterNotFoundException(Long id) {
        super("Router not found with ID: " + id);
    }
}
