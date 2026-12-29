package com.dehydratwin.haccp.dto;

import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.haccp.CorrectiveAction;
import com.dehydratwin.haccp.CorrectiveActionStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CorrectiveActionResponse(
        Long id,
        Long batchId,
        Long ccpLogId,
        String actionTaken,
        BigDecimal retestAw,
        CorrectiveActionStatus status,
        String submittedByEmail,
        String approvedByEmail,
        BatchStatus currentBatchStatus,
        OffsetDateTime createdAt
) {
    public static CorrectiveActionResponse from(CorrectiveAction ca, BatchStatus currentBatchStatus) {
        return new CorrectiveActionResponse(
                ca.getId(),
                ca.getBatch().getId(),
                ca.getCcpLog().getId(),
                ca.getActionTaken(),
                ca.getRetestAw(),
                ca.getStatus(),
                ca.getSubmittedBy().getEmail(),
                ca.getApprovedBy() != null ? ca.getApprovedBy().getEmail() : null,
                currentBatchStatus,
                ca.getCreatedAt()
        );
    }
}
