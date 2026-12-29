package com.dehydratwin.kinetics;

import com.dehydratwin.common.ApiResponse;
import com.dehydratwin.kinetics.dto.BatchKineticsHistoryResponse;
import com.dehydratwin.kinetics.dto.KineticsRunResponse;
import com.dehydratwin.kinetics.dto.PresetDatasetInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Drying Kinetics Optimizer", description = "Thin-Layer Curve Fitting (SciPy Bridge), 3-Stage Schedule & LKR Cost")
public class KineticsController {

    private final KineticsService kineticsService;

    public KineticsController(KineticsService kineticsService) {
        this.kineticsService = kineticsService;
    }

    @GetMapping("/kinetics/presets")
    @Operation(summary = "List pre-loaded commodity drying datasets and Mendeley DOI provenance metadata")
    public ResponseEntity<ApiResponse<List<PresetDatasetInfo>>> listPresets() {
        return ResponseEntity.ok(ApiResponse.ok("Preset datasets retrieved", kineticsService.listPresets()));
    }

    @PostMapping("/batches/{id}/kinetics/fit")
    @Operation(summary = "Fit thin-layer drying kinetics models for a batch using a preset dataset or CSV upload")
    public ResponseEntity<ApiResponse<KineticsRunResponse>> fitBatchKinetics(
            @PathVariable Long id,
            @RequestParam(value = "preset", required = false) String preset,
            @RequestParam(value = "targetMr", required = false) BigDecimal targetMr,
            @RequestParam(value = "file", required = false) MultipartFile file,
            Authentication authentication
    ) {
        KineticsRunResponse run = kineticsService.fitBatchKinetics(id, preset, file, targetMr, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Drying kinetics curve fitted and 3-stage schedule generated", run));
    }

    @GetMapping("/batches/{id}/kinetics")
    @Operation(summary = "Retrieve stored drying observations and fitted kinetics model runs for a batch")
    public ResponseEntity<ApiResponse<BatchKineticsHistoryResponse>> getBatchKinetics(@PathVariable Long id) {
        BatchKineticsHistoryResponse history = kineticsService.getBatchKineticsHistory(id);
        return ResponseEntity.ok(ApiResponse.ok("Batch kinetics history retrieved", history));
    }
}
