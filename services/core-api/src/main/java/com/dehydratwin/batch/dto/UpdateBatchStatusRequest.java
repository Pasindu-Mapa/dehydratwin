package com.dehydratwin.batch.dto;

import com.dehydratwin.batch.BatchStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateBatchStatusRequest(
        @NotNull(message = "Target status is required")
        BatchStatus status
) {
}
