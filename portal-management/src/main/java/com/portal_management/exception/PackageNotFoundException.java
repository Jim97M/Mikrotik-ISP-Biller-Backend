package com.portal_management.exception;

public class PackageNotFoundException extends RuntimeException {
    public PackageNotFoundException(Long id) {
        super("Package not found with ID: " + id);
    }

    public PackageNotFoundException(String message) {
        super(message);
    }
}
