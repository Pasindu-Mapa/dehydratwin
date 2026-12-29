package com.dehydratwin.batch.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateBatchRequest(
        @NotNull(message = "foodProfileId is required")
        Long foodProfileId,

        @NotNull(message = "machineId is required")
        Long machineId,

        @NotNull(message = "batchWeightKg is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "batchWeightKg must be greater than 0")
        BigDecimal batchWeightKg
) {
}
