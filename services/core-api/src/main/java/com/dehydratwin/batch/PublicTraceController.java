package com.dehydratwin.batch;

import com.dehydratwin.batch.dto.PublicTraceResponse;
import com.dehydratwin.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/trace")
@Tag(name = "Public QR Traceability", description = "Unauthenticated privacy-safe QR batch verification")
public class PublicTraceController {

    private final BatchService batchService;

    public PublicTraceController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping("/{qrToken}")
    @SecurityRequirements
    @Operation(summary = "Retrieve privacy-safe public compliance summary for a scanned batch QR token")
    public ResponseEntity<ApiResponse<PublicTraceResponse>> getPublicTrace(@PathVariable String qrToken) {
        PublicTraceResponse trace = batchService.getPublicTrace(qrToken);
        return ResponseEntity.ok(ApiResponse.ok("Public traceability record retrieved", trace));
    }
}
