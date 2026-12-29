package com.dehydratwin.haccp.dto;

import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.haccp.BatchCcpLog;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CcpLogResponse(
        Long id,
        Long batchId,
        BigDecimal measuredAw,
        BigDecimal measuredTempC,
        BigDecimal limitAw,
        boolean isCompliant,
        String recordedByEmail,
        BatchStatus resultingBatchStatus,
        OffsetDateTime createdAt
) {
    public static CcpLogResponse from(BatchCcpLog log, BatchStatus currentBatchStatus) {
        return new CcpLogResponse(
                log.getId(),
                log.getBatch().getId(),
                log.getMeasuredAw(),
                log.getMeasuredTempC(),
                log.getLimitAw(),
                log.isCompliant(),
                log.getRecordedBy().getEmail(),
                currentBatchStatus,
                log.getCreatedAt()
        );
    }
}
