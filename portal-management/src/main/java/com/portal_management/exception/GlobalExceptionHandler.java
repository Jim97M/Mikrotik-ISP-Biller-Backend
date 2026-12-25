package com.portal_management.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            RouterNotFoundException.class,
            PackageNotFoundException.class,
            PortalSessionNotFoundException.class
    })
    public ResponseEntity<Map<String, Object>> handleNotFound(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error(HttpStatus.NOT_FOUND, exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(error(HttpStatus.BAD_REQUEST, exception.getMessage()));
    }

    @ExceptionHandler(MikrotikIntegrationException.class)
    public ResponseEntity<Map<String, Object>> handleMikrotikFailure(MikrotikIntegrationException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(errorWithCause(HttpStatus.BAD_GATEWAY, exception));
    }

    private Map<String, Object> error(HttpStatus status, String message) {
        return Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message);
    }

    private Map<String, Object> errorWithCause(HttpStatus status, MikrotikIntegrationException exception) {
        String cause = exception.getCause() == null
                ? null
                : exception.getCause().getClass().getSimpleName() + ": " + exception.getCause().getMessage();
        return Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", exception.getMessage(),
                "cause", cause == null ? "Unknown MikroTik API failure" : cause);
    }
}
