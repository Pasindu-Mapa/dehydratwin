package com.dehydratwin.kinetics.dto;

import java.util.List;

public record BatchKineticsHistoryResponse(
        Long batchId,
        String batchCode,
        List<DryingObservationDto> observations,
        List<KineticsRunResponse> runs
) {
}
