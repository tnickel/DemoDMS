package com.demodms.util;

import org.springframework.http.HttpStatus;

/**
 * Strukturierte API-Exceptions mit HTTP-Status und Error-Code.
 * Keine generischen "Internal Server Error" – jeder Fehler hat einen sprechenden Code.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public ApiException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    // ── Häufige Fehler als Factory-Methoden ──

    public static ApiException notFound(String entity, Object id) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND",
            entity + " mit ID " + id + " nicht gefunden.");
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "CONFLICT", message);
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }

    public static ApiException gobdViolation(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "GOBD_VIOLATION", message);
    }
}
