package com.dehydratwin.kinetics.dto;

import java.math.BigDecimal;
import java.util.List;

public record MlKineticsRequest(
        List<DryingObservationDto> observations,
        BigDecimal machineMaxTempC,
        BigDecimal foodMaxSafeTempC,
        BigDecimal ratedPowerKw,
        BigDecimal electricityRateLkrPerKwh,
        BigDecimal targetMr,
        String datasetLabel
) {
}
