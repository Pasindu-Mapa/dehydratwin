package com.dehydratwin.profile.dto;

import com.dehydratwin.profile.MachineProfile;

import java.math.BigDecimal;

public record MachineProfileResponse(
        Long id,
        String name,
        String dryerType,
        Integer trayCount,
        BigDecimal maxTempC,
        BigDecimal ratedPowerKw,
        BigDecimal electricityRateLkrPerKwh
) {
    public static MachineProfileResponse from(MachineProfile profile) {
        return new MachineProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getDryerType(),
                profile.getTrayCount(),
                profile.getMaxTempC(),
                profile.getRatedPowerKw(),
                profile.getElectricityRateLkrPerKwh()
        );
    }
}
