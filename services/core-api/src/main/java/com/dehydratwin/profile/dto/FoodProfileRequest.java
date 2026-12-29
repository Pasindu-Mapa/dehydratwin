package com.dehydratwin.profile.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record FoodProfileRequest(
        @NotBlank(message = "Food name is required")
        @Size(max = 150, message = "Food name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Category is required")
        @Size(max = 80, message = "Category must not exceed 80 characters")
        String category,

        @NotNull(message = "Target maximum water activity (aw) is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "targetAwMax must be strictly greater than 0")
        @DecimalMax(value = "1.0", inclusive = false, message = "targetAwMax must be strictly less than 1")
        BigDecimal targetAwMax,

        @NotNull(message = "Maximum safe temperature is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "maxSafeTempC must be greater than 0")
        BigDecimal maxSafeTempC
) {
}
