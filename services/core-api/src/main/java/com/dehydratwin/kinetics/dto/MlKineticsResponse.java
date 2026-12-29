package com.dehydratwin.kinetics.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Map;

public record MlKineticsResponse(
        String bestModel,
        Map<String, BigDecimal> bestParams,
        BigDecimal r2,
        BigDecimal rmse,
        BigDecimal mae,
        String moistureRatioSource,
        String datasetLabel,
        JsonNode models,
        JsonNode residuals,
        JsonNode fittedCurve,
        JsonNode schedule,
        BigDecimal estCostLkr,
        String disclaimer
) {
}
