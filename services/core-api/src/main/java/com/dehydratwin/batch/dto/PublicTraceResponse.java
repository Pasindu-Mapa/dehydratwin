package com.dehydratwin.batch.dto;

import com.dehydratwin.batch.BatchStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PublicTraceResponse(
        String batchCode,
        String foodName,
        String foodCategory,
        String machineName,
        String dryerType,
        BatchStatus status,
        BigDecimal batchWeightKg,
        BigDecimal targetAwMax,
        BigDecimal latestMeasuredAw,
        Boolean isCompliant,
        boolean correctiveActionCompleted,
        OffsetDateTime createdAt,
        OffsetDateTime lastCheckedAt,
        String disclaimer
) {
}
