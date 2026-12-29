package com.dehydratwin.haccp;

import com.dehydratwin.common.ApiResponse;
import com.dehydratwin.haccp.dto.BatchApprovalRequest;
import com.dehydratwin.haccp.dto.CcpCheckRequest;
import com.dehydratwin.haccp.dto.CcpLogResponse;
import com.dehydratwin.haccp.dto.CorrectiveActionRequest;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/batches/{id}")
@Tag(name = "HACCP & Food Safety", description = "CCP Water Activity Checks, Auto-HOLD, Corrective Actions & Admin Approval")
public class HaccpController {

    private final HaccpService haccpService;

    public HaccpController(HaccpService haccpService) {
        this.haccpService = haccpService;
    }

    @PostMapping("/ccp-check")
    @Operation(summary = "Record a CCP Water Activity (aw) check; automatically transitions batch to PASSED or HOLD")
    public ResponseEntity<ApiResponse<CcpLogResponse>> recordCcpCheck(
            @PathVariable Long id,
            @Valid @RequestBody CcpCheckRequest request,
            Authentication authentication
    ) {
        CcpLogResponse result = haccpService.recordCcpCheck(id, request, authentication);
        String msg = result.isCompliant()
                ? "CCP check compliant — batch transitioned to PASSED"
                : "CCP critical limit breached — batch automatically placed on HOLD";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(msg, result));
    }

    @PostMapping("/corrective-actions")
    @Operation(summary = "Submit a corrective action and re-test aw for a batch currently in HOLD")
    public ResponseEntity<ApiResponse<CorrectiveActionResponse>> submitCorrectiveAction(
            @PathVariable Long id,
            @Valid @RequestBody CorrectiveActionRequest request,
            Authentication authentication
    ) {
        CorrectiveActionResponse created = haccpService.submitCorrectiveAction(id, request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Corrective action submitted for admin review", created));
    }

    @PostMapping("/approve")
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Approve (PASSED) or Reject (REJECTED) a HOLD batch after reviewing corrective action (OWNER_ADMIN only)")
    public ResponseEntity<ApiResponse<CorrectiveActionResponse>> approveOrRejectBatch(
            @PathVariable Long id,
            @Valid @RequestBody BatchApprovalRequest request,
            Authentication authentication
    ) {
        CorrectiveActionResponse resolved = haccpService.approveOrRejectBatch(id, request, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Batch disposition recorded: " + resolved.currentBatchStatus(), resolved));
    }
}
