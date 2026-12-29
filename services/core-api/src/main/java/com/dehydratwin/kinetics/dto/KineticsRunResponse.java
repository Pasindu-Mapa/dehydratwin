package com.dehydratwin.kinetics.dto;

import com.dehydratwin.kinetics.KineticsModelRun;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record KineticsRunResponse(
        Long id,
        Long batchId,
        String bestModel,
        JsonNode params,
        BigDecimal r2,
        BigDecimal rmse,
        BigDecimal mae,
        JsonNode schedule,
        BigDecimal estCostLkr,
        OffsetDateTime createdAt
) {
    public static KineticsRunResponse from(KineticsModelRun run, ObjectMapper objectMapper) {
        try {
            JsonNode paramsNode = objectMapper.readTree(run.getParamsJsonb());
            JsonNode scheduleNode = objectMapper.readTree(run.getScheduleJsonb());
            return new KineticsRunResponse(
                    run.getId(),
                    run.getBatch().getId(),
                    run.getBestModel(),
                    paramsNode,
                    run.getR2(),
                    run.getRmse(),
                    run.getMae(),
                    scheduleNode,
                    run.getEstCostLkr(),
                    run.getCreatedAt()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Corrupted JSONB column in kinetics_model_runs id=" + run.getId(), ex);
        }
    }
}
