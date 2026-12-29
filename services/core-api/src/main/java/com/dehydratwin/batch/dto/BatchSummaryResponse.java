package com.dehydratwin.batch.dto;

import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.FoodBatch;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record BatchSummaryResponse(
        Long id,
        String batchCode,
        BatchStatus status,
        BigDecimal batchWeightKg,
        String qrToken,
        Long foodProfileId,
        String foodName,
        BigDecimal targetAwMax,
        Long machineId,
        String machineName,
        String createdByEmail,
        OffsetDateTime createdAt
) {
    public static BatchSummaryResponse from(FoodBatch batch) {
        return new BatchSummaryResponse(
                batch.getId(),
                batch.getBatchCode(),
                batch.getStatus(),
                batch.getBatchWeightKg(),
                batch.getQrToken(),
                batch.getFoodProfile().getId(),
                batch.getFoodProfile().getName(),
                batch.getFoodProfile().getTargetAwMax(),
                batch.getMachine().getId(),
                batch.getMachine().getName(),
                batch.getCreatedBy().getEmail(),
                batch.getCreatedAt()
        );
    }
}
