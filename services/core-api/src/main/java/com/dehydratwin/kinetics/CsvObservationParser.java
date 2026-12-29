package com.dehydratwin.kinetics;

import com.dehydratwin.common.BusinessException;
import com.dehydratwin.kinetics.dto.DryingObservationDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CsvObservationParser {

    public static final int MIN_OBSERVATIONS = 5;
    public static final int MAX_OBSERVATIONS = 2000;

    public List<DryingObservationDto> parse(InputStream inputStream) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String headerLine = null;
            int lineNumber = 0;

            while ((headerLine = reader.readLine()) != null) {
                lineNumber++;
                String cleaned = headerLine.replace("\uFEFF", "").trim();
                if (!cleaned.isEmpty() && !cleaned.startsWith("#")) {
                    headerLine = cleaned;
                    break;
                }
            }

            if (headerLine == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CSV", "CSV file is empty");
            }

            String[] rawHeaders = headerLine.split(",", -1);
            Map<String, Integer> headerIndex = new HashMap<>();
            for (int i = 0; i < rawHeaders.length; i++) {
                String col = rawHeaders[i].trim().toLowerCase(Locale.ROOT);
                if (!col.isEmpty()) {
                    headerIndex.put(col, i);
                }
            }

            Integer timeIdx = headerIndex.get("time_min");
            Integer mrIdx = headerIndex.get("moisture_ratio");
            Integer weightIdx = headerIndex.get("weight_g");
            Integer tempIdx = headerIndex.containsKey("temp_c")
                    ? headerIndex.get("temp_c")
                    : headerIndex.get("temperature_c");

            if (timeIdx == null) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_CSV",
                        "CSV header must contain 'time_min'"
                );
            }
            if (mrIdx == null && weightIdx == null) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_CSV",
                        "CSV header must contain at least one of 'moisture_ratio' or 'weight_g'"
                );
            }

            List<DryingObservationDto> observations = new ArrayList<>();
            String rowLine;
            while ((rowLine = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = rowLine.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (observations.size() >= MAX_OBSERVATIONS) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_CSV",
                            "CSV exceeds maximum allowed row count (" + MAX_OBSERVATIONS + ")"
                    );
                }

                String[] cells = trimmed.split(",", -1);
                BigDecimal timeMin = parseRequiredDecimal(cells, timeIdx, "time_min", lineNumber);
                if (timeMin.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_CSV",
                            "Negative time_min at line " + lineNumber
                    );
                }

                BigDecimal mr = parseOptionalDecimal(cells, mrIdx, "moisture_ratio", lineNumber);
                if (mr != null && (mr.compareTo(BigDecimal.ZERO) < 0 || mr.compareTo(new BigDecimal("1.5")) > 0)) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_CSV",
                            "moisture_ratio out of bounds [0, 1.5] at line " + lineNumber
                    );
                }

                BigDecimal weightG = parseOptionalDecimal(cells, weightIdx, "weight_g", lineNumber);
                if (weightG != null && weightG.compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_CSV",
                            "Negative weight_g at line " + lineNumber
                    );
                }

                if (mr == null && weightG == null) {
                    throw new BusinessException(
                            HttpStatus.BAD_REQUEST,
                            "INVALID_CSV",
                            "Missing both moisture_ratio and weight_g at line " + lineNumber
                    );
                }

                BigDecimal tempC = parseOptionalDecimal(cells, tempIdx, "temp_c", lineNumber);
                observations.add(new DryingObservationDto(timeMin, mr, weightG, tempC));
            }

            if (observations.size() < MIN_OBSERVATIONS) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_CSV",
                        "At least " + MIN_OBSERVATIONS + " valid data rows are required (found "
                                + observations.size() + ")"
                );
            }

            return observations;
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CSV", "Unable to read CSV stream");
        }
    }

    private BigDecimal parseRequiredDecimal(String[] cells, int idx, String colName, int lineNumber) {
        if (idx >= cells.length || cells[idx].trim().isEmpty()) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CSV",
                    "Missing required value for '" + colName + "' at line " + lineNumber
            );
        }
        return toDecimal(cells[idx].trim(), colName, lineNumber);
    }

    private BigDecimal parseOptionalDecimal(String[] cells, Integer idx, String colName, int lineNumber) {
        if (idx == null || idx >= cells.length) {
            return null;
        }
        String raw = cells[idx].trim();
        if (raw.isEmpty()) {
            return null;
        }
        return toDecimal(raw, colName, lineNumber);
    }

    private BigDecimal toDecimal(String raw, String colName, int lineNumber) {
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CSV",
                    "Non-numeric value '" + raw + "' for column '" + colName + "' at line " + lineNumber
            );
        }
    }
}
