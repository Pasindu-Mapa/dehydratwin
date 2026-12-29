package com.dehydratwin.kinetics;

import com.dehydratwin.common.BusinessException;
import com.dehydratwin.kinetics.dto.DryingObservationDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvObservationParserTest {

    private final CsvObservationParser parser = new CsvObservationParser();

    @Test
    void parse_withUtf8BomAndTemperatureAlias_returnsObservations() {
        String csv = "\uFEFFtime_min,moisture_ratio,weight_g,temperature_c\n"
                + "0,1.0000,200.0,60.0\n"
                + "30,0.7200,151.0,60.1\n"
                + "60,0.5100,114.2,60.0\n"
                + "90,0.3400,84.5,59.9\n"
                + "120,0.2100,61.8,60.0\n";

        List<DryingObservationDto> rows = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))
        );

        assertThat(rows).hasSize(5);
        assertThat(rows.get(0).timeMin()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(rows.get(0).moistureRatio()).isEqualByComparingTo("1.0000");
        assertThat(rows.get(0).tempC()).isEqualByComparingTo("60.0");
    }

    @Test
    void parse_withWeightOnlyColumns_allowsNullMoistureRatio() {
        String csv = "time_min,weight_g\n"
                + "0,200.0\n"
                + "20,165.0\n"
                + "40,135.0\n"
                + "60,108.0\n"
                + "80,85.0\n";

        List<DryingObservationDto> rows = parser.parse(
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))
        );

        assertThat(rows).hasSize(5);
        assertThat(rows.get(2).moistureRatio()).isNull();
        assertThat(rows.get(2).weightG()).isEqualByComparingTo("135.0");
    }

    @Test
    void parse_withMissingRequiredColumns_throws400InvalidCsv() {
        String csv = "moisture_ratio,temp_c\n1.0,60\n0.8,60\n0.6,60\n0.4,60\n0.2,60\n";

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(be.getErrorCode()).isEqualTo("INVALID_CSV");
                });
    }

    @Test
    void parse_withNonNumericCellOrTooFewRows_throws400InvalidCsvWithLineInfo() {
        String badCellCsv = "time_min,moisture_ratio\n"
                + "0,1.0\n"
                + "30,abc\n"
                + "60,0.5\n"
                + "90,0.3\n"
                + "120,0.1\n";

        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(badCellCsv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("line 3");

        String shortCsv = "time_min,moisture_ratio\n0,1.0\n30,0.7\n60,0.4\n";
        assertThatThrownBy(() -> parser.parse(new ByteArrayInputStream(shortCsv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("At least 5");
    }
}
