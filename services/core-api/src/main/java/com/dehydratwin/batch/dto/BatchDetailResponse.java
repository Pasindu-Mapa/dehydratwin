package com.dehydratwin.batch.dto;

import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.haccp.dto.AuditEventResponse;
import com.dehydratwin.haccp.dto.CcpLogResponse;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import com.dehydratwin.kinetics.dto.KineticsRunResponse;
import com.dehydratwin.profile.dto.FoodProfileResponse;
import com.dehydratwin.profile.dto.MachineProfileResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record BatchDetailResponse(
        Long id,
        String batchCode,
        BatchStatus status,
        BigDecimal batchWeightKg,
        String qrToken,
        FoodProfileResponse foodProfile,
        MachineProfileResponse machine,
        String createdByEmail,
        String createdByName,
        OffsetDateTime createdAt,
        List<KineticsRunResponse> kineticsRuns,
        List<CcpLogResponse> ccpLogs,
        List<CorrectiveActionResponse> correctiveActions,
        List<AuditEventResponse> auditEvents
) {
}
