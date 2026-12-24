package com.portal_management.exception;

public class PortalSessionNotFoundException extends RuntimeException {
    public PortalSessionNotFoundException(Long id) {
        super("Portal session not found with ID: " + id);
    }
}
