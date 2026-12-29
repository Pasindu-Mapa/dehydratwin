package com.dehydratwin.kinetics.dto;

public record PresetDatasetInfo(
        String key,
        String label,
        String commodity,
        String referenceDoi,
        String provenance,
        String filename
) {
}
