package com.dehydratwin.kinetics;

import com.dehydratwin.common.BusinessException;
import com.dehydratwin.kinetics.dto.DryingObservationDto;
import com.dehydratwin.kinetics.dto.PresetDatasetInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class PresetDatasetLoader {

    private static final String PROVENANCE_NOTE =
            "SYNTHETIC_CALIBRATED_DEMO (representative curve calibrated to cited Mendeley conditions; replaceable with raw Mendeley CSV)";

    private static final Map<String, PresetDatasetInfo> PRESETS = buildPresetMap();

    private final CsvObservationParser csvParser;
    private final String configuredDatasetsDir;

    public PresetDatasetLoader(
            CsvObservationParser csvParser,
            @Value("${app.datasets.dir:}") String configuredDatasetsDir
    ) {
        this.csvParser = csvParser;
        this.configuredDatasetsDir = configuredDatasetsDir;
    }

    public List<PresetDatasetInfo> listPresets() {
        return List.copyOf(PRESETS.values());
    }

    public PresetDatasetInfo getPresetInfo(String presetKey) {
        if (!StringUtils.hasText(presetKey)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PRESET", "Preset key cannot be blank");
        }
        String normalized = presetKey.trim().toLowerCase(Locale.ROOT);
        PresetDatasetInfo info = PRESETS.get(normalized);
        if (info == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "UNKNOWN_PRESET",
                    "Unknown preset '" + presetKey + "'. Allowed presets: " + PRESETS.keySet()
            );
        }
        return info;
    }

    public List<DryingObservationDto> loadObservations(String presetKey) {
        PresetDatasetInfo info = getPresetInfo(presetKey);
        Path datasetsDir = resolveDatasetsDirectory();
        Path csvPath = datasetsDir.resolve(info.filename()).normalize();

        if (!csvPath.startsWith(datasetsDir) || !Files.isRegularFile(csvPath)) {
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "PRESET_FILE_MISSING",
                    "Preset dataset file not found: " + info.filename()
            );
        }

        try (InputStream in = Files.newInputStream(csvPath)) {
            return csvParser.parse(in);
        } catch (IOException ex) {
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "PRESET_READ_ERROR",
                    "Failed to read preset dataset: " + info.filename()
            );
        }
    }

    private Path resolveDatasetsDirectory() {
        if (StringUtils.hasText(configuredDatasetsDir)) {
            Path custom = Path.of(configuredDatasetsDir).toAbsolutePath().normalize();
            if (Files.isDirectory(custom)) {
                return custom;
            }
        }

        List<Path> candidates = List.of(
                Path.of("../../datasets"),
                Path.of("datasets")
        );
        for (Path candidate : candidates) {
            Path abs = candidate.toAbsolutePath().normalize();
            if (Files.isDirectory(abs)) {
                return abs;
            }
        }

        throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "DATASETS_DIR_NOT_FOUND",
                "Could not locate datasets/ directory"
        );
    }

    private static Map<String, PresetDatasetInfo> buildPresetMap() {
        Map<String, PresetDatasetInfo> map = new LinkedHashMap<>();
        map.put("ginger", new PresetDatasetInfo(
                "ginger",
                "Ginger Slices (2 mm, 60 C Convective)",
                "Ginger Slices",
                "10.17632/zkvb73tn79.2",
                PROVENANCE_NOTE,
                "ginger.csv"
        ));
        map.put("beetroot", new PresetDatasetInfo(
                "beetroot",
                "Beetroot Cubes (10 mm, 65 C Convective)",
                "Beetroot Slices",
                "10.17632/zkvb73tn79.2",
                PROVENANCE_NOTE,
                "beetroot.csv"
        ));
        map.put("oyster_mushroom", new PresetDatasetInfo(
                "oyster_mushroom",
                "Oyster Mushroom (Pleurotus ostreatus, 60 C Tray Dryer)",
                "Oyster Mushroom",
                "10.17632/y8yrky75b2.1",
                PROVENANCE_NOTE,
                "oyster_mushroom.csv"
        ));
        return Map.copyOf(map);
    }
}
