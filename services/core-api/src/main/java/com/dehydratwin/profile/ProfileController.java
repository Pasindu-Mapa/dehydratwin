package com.dehydratwin.profile;

import com.dehydratwin.common.ApiResponse;
import com.dehydratwin.profile.dto.FoodProfileRequest;
import com.dehydratwin.profile.dto.FoodProfileResponse;
import com.dehydratwin.profile.dto.MachineProfileRequest;
import com.dehydratwin.profile.dto.MachineProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Profiles", description = "Machine Profiles and Food Safety Profiles (OWNER_ADMIN write, OPERATOR read)")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/machines")
    @Operation(summary = "List all mechanical dryer profiles")
    public ResponseEntity<ApiResponse<List<MachineProfileResponse>>> listMachines() {
        return ResponseEntity.ok(ApiResponse.ok("Machine profiles retrieved", profileService.listMachines()));
    }

    @GetMapping("/machines/{id}")
    @Operation(summary = "Get a single machine profile by ID")
    public ResponseEntity<ApiResponse<MachineProfileResponse>> getMachine(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Machine profile retrieved", profileService.getMachine(id)));
    }

    @PostMapping("/machines")
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Create a new mechanical dryer profile (OWNER_ADMIN only)")
    public ResponseEntity<ApiResponse<MachineProfileResponse>> createMachine(
            @Valid @RequestBody MachineProfileRequest request,
            Authentication authentication
    ) {
        MachineProfileResponse created = profileService.createMachine(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Machine profile created", created));
    }

    @PutMapping("/machines/{id}")
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Update an existing mechanical dryer profile (OWNER_ADMIN only)")
    public ResponseEntity<ApiResponse<MachineProfileResponse>> updateMachine(
            @PathVariable Long id,
            @Valid @RequestBody MachineProfileRequest request,
            Authentication authentication
    ) {
        MachineProfileResponse updated = profileService.updateMachine(id, request, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Machine profile updated", updated));
    }

    @GetMapping("/foods")
    @Operation(summary = "List all food dehydration safety profiles")
    public ResponseEntity<ApiResponse<List<FoodProfileResponse>>> listFoods() {
        return ResponseEntity.ok(ApiResponse.ok("Food profiles retrieved", profileService.listFoods()));
    }

    @GetMapping("/foods/{id}")
    @Operation(summary = "Get a single food profile by ID")
    public ResponseEntity<ApiResponse<FoodProfileResponse>> getFood(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Food profile retrieved", profileService.getFood(id)));
    }

    @PostMapping("/foods")
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Create a new food safety profile (OWNER_ADMIN only)")
    public ResponseEntity<ApiResponse<FoodProfileResponse>> createFood(
            @Valid @RequestBody FoodProfileRequest request,
            Authentication authentication
    ) {
        FoodProfileResponse created = profileService.createFood(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Food profile created", created));
    }

    @PutMapping("/foods/{id}")
    @PreAuthorize("hasRole('OWNER_ADMIN')")
    @Operation(summary = "Update an existing food safety profile (OWNER_ADMIN only)")
    public ResponseEntity<ApiResponse<FoodProfileResponse>> updateFood(
            @PathVariable Long id,
            @Valid @RequestBody FoodProfileRequest request,
            Authentication authentication
    ) {
        FoodProfileResponse updated = profileService.updateFood(id, request, authentication);
        return ResponseEntity.ok(ApiResponse.ok("Food profile updated", updated));
    }
}
