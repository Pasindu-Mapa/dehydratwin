package com.dehydratwin.common;

import java.time.Instant;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        String correlationId,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(
                true,
                message,
                data,
                CorrelationIdFilter.currentCorrelationId(),
                Instant.now()
        );
    }
}
