package com.dehydratwin.kinetics.dto;

import com.dehydratwin.kinetics.DryingObservation;

import java.math.BigDecimal;

public record DryingObservationDto(
        BigDecimal timeMin,
        BigDecimal moistureRatio,
        BigDecimal weightG,
        BigDecimal tempC
) {
    public static DryingObservationDto from(DryingObservation obs) {
        return new DryingObservationDto(
                obs.getTimeMin(),
                obs.getMoistureRatio(),
                obs.getWeightG(),
                obs.getTempC()
        );
    }
}
