package com.dehydratwin.profile.dto;

import com.dehydratwin.profile.FoodProfile;

import java.math.BigDecimal;

public record FoodProfileResponse(
        Long id,
        String name,
        String category,
        BigDecimal targetAwMax,
        BigDecimal maxSafeTempC
) {
    public static FoodProfileResponse from(FoodProfile profile) {
        return new FoodProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getCategory(),
                profile.getTargetAwMax(),
                profile.getMaxSafeTempC()
        );
    }
}
