package com.dehydratwin.haccp;

import com.dehydratwin.common.ApiResponse;
import com.dehydratwin.haccp.dto.AuditEventResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-events")
@Tag(name = "Audit Trail", description = "Immutable append-only HACCP & security audit log (OWNER_ADMIN only)")
public class AuditEventController {

    private final AuditEventService auditEventService;

    public AuditEventController(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    @GetMapping
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Query immutable audit events filtered optionally by batchId or eventType")
    public ResponseEntity<ApiResponse<List<AuditEventResponse>>> listAuditEvents(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) String eventType
    ) {
        List<AuditEventResponse> events = auditEventService.findEvents(batchId, eventType);
        return ResponseEntity.ok(ApiResponse.ok("Audit events retrieved", events));
    }
}
