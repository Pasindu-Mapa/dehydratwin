package com.dehydratwin.haccp.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CorrectiveActionRequest(
        Long ccpLogId,

        @NotBlank(message = "actionTaken description is required")
        String actionTaken,

        @DecimalMin(value = "0.0", inclusive = false, message = "retestAw must be strictly greater than 0")
        @DecimalMax(value = "1.0", inclusive = false, message = "retestAw must be strictly less than 1")
        BigDecimal retestAw
) {
}
