package com.dehydratwin.haccp;

import com.dehydratwin.auth.User;
import com.dehydratwin.common.CorrelationIdFilter;
import com.dehydratwin.haccp.dto.AuditEventResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;

    public AuditEventService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional
    public AuditEvent record(String actorEmail, String actorRole, String eventType, Long batchId, String summary) {
        AuditEvent event = new AuditEvent(
                CorrelationIdFilter.currentCorrelationId(),
                actorEmail,
                actorRole,
                eventType,
                batchId,
                summary
        );
        return auditEventRepository.save(event);
    }

    @Transactional
    public AuditEvent record(User actor, String eventType, Long batchId, String summary) {
        return record(actor.getEmail(), actor.getRole().name(), eventType, batchId, summary);
    }

    @Transactional
    public AuditEvent record(Authentication authentication, String eventType, Long batchId, String summary) {
        String email = authentication != null ? authentication.getName() : "SYSTEM";
        String role = extractRole(authentication);
        return record(email, role, eventType, batchId, summary);
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> findEvents(Long batchId, String eventType) {
        List<AuditEvent> events;
        boolean hasBatch = batchId != null;
        boolean hasType = StringUtils.hasText(eventType);

        if (hasBatch && hasType) {
            events = auditEventRepository.findByBatchIdAndEventTypeIgnoreCaseOrderByCreatedAtDesc(
                    batchId,
                    eventType.trim()
            );
        } else if (hasBatch) {
            events = auditEventRepository.findByBatchIdOrderByCreatedAtDesc(batchId);
        } else if (hasType) {
            events = auditEventRepository.findByEventTypeIgnoreCaseOrderByCreatedAtDesc(eventType.trim());
        } else {
            events = auditEventRepository.findAllByOrderByCreatedAtDesc();
        }

        return events.stream()
                .map(AuditEventResponse::from)
                .toList();
    }

    public static String extractRole(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return "UNKNOWN";
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                .findFirst()
                .orElse("UNKNOWN");
    }
}
