package com.dehydratwin.haccp.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CcpCheckRequest(
        @NotNull(message = "measuredAw is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "measuredAw must be strictly greater than 0")
        @DecimalMax(value = "1.0", inclusive = false, message = "measuredAw must be strictly less than 1")
        BigDecimal measuredAw,

        BigDecimal measuredTempC
) {
}
