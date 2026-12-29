package com.dehydratwin.batch;

import com.dehydratwin.batch.dto.BatchDetailResponse;
import com.dehydratwin.batch.dto.BatchSummaryResponse;
import com.dehydratwin.batch.dto.CreateBatchRequest;
import com.dehydratwin.batch.dto.UpdateBatchStatusRequest;
import com.dehydratwin.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/batches")
@Tag(name = "Batches", description = "Food Dehydration Batch Lifecycle Management")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    @Operation(summary = "List food batches optionally filtered by status")
    public ResponseEntity<ApiResponse<List<BatchSummaryResponse>>> listBatches(
            @RequestParam(required = false) BatchStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Batches retrieved", batchService.listBatches(status)));
    }

    @PostMapping
    @Operation(summary = "Create a new food dehydration batch in PLANNED status")
    public ResponseEntity<ApiResponse<BatchSummaryResponse>> createBatch(
            @Valid @RequestBody CreateBatchRequest request,
            Authentication authentication
    ) {
        BatchSummaryResponse created = batchService.createBatch(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Batch created", created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve complete batch details including CCP logs, corrective actions, and audit history")
    public ResponseEntity<ApiResponse<BatchDetailResponse>> getBatch(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Batch detail retrieved", batchService.getBatchDetail(id)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Advance batch status along manual operational stages (PLANNED -> DRYING -> QA_CHECK)")
    public ResponseEntity<ApiResponse<BatchSummaryResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBatchStatusRequest request,
            Authentication authentication
    ) {
        BatchSummaryResponse updated = batchService.updateManualStatus(id, request, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Batch status updated", updated));
    }
}
