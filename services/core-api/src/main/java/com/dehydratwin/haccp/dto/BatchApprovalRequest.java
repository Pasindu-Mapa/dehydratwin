package com.dehydratwin.haccp.dto;

import com.dehydratwin.batch.BatchStatus;
import jakarta.validation.constraints.NotNull;

public record BatchApprovalRequest(
        @NotNull(message = "Approval decision (PASSED or REJECTED) is required")
        BatchStatus decision,

        Long correctiveActionId
) {
}
