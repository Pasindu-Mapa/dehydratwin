package com.dehydratwin.haccp.dto;

import com.dehydratwin.haccp.AuditEvent;

import java.time.OffsetDateTime;

public record AuditEventResponse(
        Long id,
        String correlationId,
        String actorEmail,
        String actorRole,
        String eventType,
        Long batchId,
        String summary,
        OffsetDateTime createdAt
) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getCorrelationId(),
                event.getActorEmail(),
                event.getActorRole(),
                event.getEventType(),
                event.getBatchId(),
                event.getSummary(),
                event.getCreatedAt()
        );
    }
}
