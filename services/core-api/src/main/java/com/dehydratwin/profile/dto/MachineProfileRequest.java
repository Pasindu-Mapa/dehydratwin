package com.dehydratwin.profile.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MachineProfileRequest(
        @NotBlank(message = "Machine name is required")
        @Size(max = 150, message = "Machine name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Dryer type is required")
        @Size(max = 80, message = "Dryer type must not exceed 80 characters")
        String dryerType,

        @NotNull(message = "Tray count is required")
        @Min(value = 1, message = "Tray count must be at least 1")
        Integer trayCount,

        @NotNull(message = "Maximum temperature is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Maximum temperature must be greater than 0")
        BigDecimal maxTempC,

        @NotNull(message = "Rated power (kW) is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Rated power (kW) must be greater than 0")
        BigDecimal ratedPowerKw,

        @NotNull(message = "Electricity rate (LKR/kWh) is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Electricity rate cannot be negative")
        BigDecimal electricityRateLkrPerKwh
) {
}
