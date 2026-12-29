package com.dehydratwin.common;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        boolean success,
        int status,
        String errorCode,
        String message,
        Map<String, String> fieldErrors,
        String correlationId,
        Instant timestamp
) {
    public static ErrorResponse of(int status, String errorCode, String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(
                false,
                status,
                errorCode,
                message,
                fieldErrors,
                CorrelationIdFilter.currentCorrelationId(),
                Instant.now()
        );
    }

    public static ErrorResponse of(int status, String errorCode, String message) {
        return of(status, errorCode, message, null);
    }
}
