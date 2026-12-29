package com.dehydratwin.kinetics;

import com.dehydratwin.auth.Role;
import com.dehydratwin.auth.User;
import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.FoodBatch;
import com.dehydratwin.batch.FoodBatchRepository;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.AuditEventService;
import com.dehydratwin.kinetics.dto.DryingObservationDto;
import com.dehydratwin.kinetics.dto.KineticsRunResponse;
import com.dehydratwin.kinetics.dto.MlKineticsResponse;
import com.dehydratwin.kinetics.dto.PresetDatasetInfo;
import com.dehydratwin.profile.FoodProfile;
import com.dehydratwin.profile.MachineProfile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KineticsServiceTest {

    @Mock
    private FoodBatchRepository foodBatchRepository;

    @Mock
    private DryingObservationRepository dryingObservationRepository;

    @Mock
    private KineticsModelRunRepository kineticsModelRunRepository;

    @Mock
    private PresetDatasetLoader presetDatasetLoader;

    @Mock
    private MlEngineClient mlEngineClient;

    @Mock
    private AuditEventService auditEventService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CsvObservationParser csvParser = new CsvObservationParser();

    private KineticsService kineticsService;
    private FoodBatch dryingBatch;
    private Authentication operatorAuth;

    @BeforeEach
    void setUp() {
        kineticsService = new KineticsService(
                foodBatchRepository,
                dryingObservationRepository,
                kineticsModelRunRepository,
                csvParser,
                presetDatasetLoader,
                mlEngineClient,
                auditEventService,
                objectMapper
        );

        User operator = new User("operator@dehydratwin.local", "hash", "Operator", Role.OPERATOR);
        operator.setId(2L);

        FoodProfile ginger = new FoodProfile(
                "Ginger Slices", "VEGETABLE_SPICE", new BigDecimal("0.6000"), new BigDecimal("65.0000")
        );
        ginger.setId(1L);

        MachineProfile dryer = new MachineProfile(
                "Cabinet Tray Dryer A", "ELECTRIC_TRAY_DRYER", 12,
                new BigDecimal("80.0000"), new BigDecimal("2.5000"), new BigDecimal("45.00")
        );
        dryer.setId(1L);

        dryingBatch = new FoodBatch(
                "BTH-20261229-AA11BB", ginger, dryer, BatchStatus.DRYING,
                new BigDecimal("15.0000"), "qr-abc", operator
        );
        dryingBatch.setId(20L);

        operatorAuth = new UsernamePasswordAuthenticationToken(
                "operator@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"))
        );
    }

    @Test
    void fitBatchKinetics_withPreset_persistsObservationsModelRunAndAuditEvent() throws Exception {
        PresetDatasetInfo info = new PresetDatasetInfo(
                "ginger", "Ginger", "Ginger Slices", "10.17632/zkvb73tn79.2", "DEMO", "ginger.csv"
        );
        List<DryingObservationDto> obs = List.of(
                new DryingObservationDto(new BigDecimal("0"), new BigDecimal("1.0"), null, null),
                new DryingObservationDto(new BigDecimal("30"), new BigDecimal("0.7"), null, null),
                new DryingObservationDto(new BigDecimal("60"), new BigDecimal("0.5"), null, null),
                new DryingObservationDto(new BigDecimal("90"), new BigDecimal("0.3"), null, null),
                new DryingObservationDto(new BigDecimal("120"), new BigDecimal("0.15"), null, null)
        );

        MlKineticsResponse mlResp = new MlKineticsResponse(
                "Page",
                Map.of("k", new BigDecimal("0.0085"), "n", new BigDecimal("1.12")),
                new BigDecimal("0.999400"),
                new BigDecimal("0.004200"),
                new BigDecimal("0.003100"),
                "PROVIDED",
                "preset:ginger",
                objectMapper.readTree("[{\"modelName\":\"Page\",\"converged\":true}]"),
                objectMapper.readTree("[{\"timeMin\":0,\"residual\":0.0}]"),
                objectMapper.readTree("[{\"timeMin\":0,\"predictedMr\":1.0}]"),
                objectMapper.readTree("{\"tempCapC\":65.0,\"totalDurationMin\":148.5,\"stages\":[]}"),
                new BigDecimal("278.44"),
                "Scientific disclaimer"
        );

        when(foodBatchRepository.findWithDetailsById(20L)).thenReturn(Optional.of(dryingBatch));
        when(presetDatasetLoader.getPresetInfo("ginger")).thenReturn(info);
        when(presetDatasetLoader.loadObservations("ginger")).thenReturn(obs);
        when(mlEngineClient.fitKinetics(any())).thenReturn(mlResp);
        when(kineticsModelRunRepository.save(any(KineticsModelRun.class))).thenAnswer(inv -> {
            KineticsModelRun run = inv.getArgument(0);
            run.setId(501L);
            run.setCreatedAt(OffsetDateTime.now());
            return run;
        });

        KineticsRunResponse response = kineticsService.fitBatchKinetics(
                20L, "ginger", null, null, operatorAuth
        );

        assertThat(response.id()).isEqualTo(501L);
        assertThat(response.bestModel()).isEqualTo("Page");
        assertThat(response.r2()).isEqualByComparingTo("0.999400");
        assertThat(response.estCostLkr()).isEqualByComparingTo("278.44");
        assertThat(response.schedule().get("tempCapC").asDouble()).isEqualTo(65.0);
        assertThat(response.schedule().get("disclaimer").asText()).isEqualTo("Scientific disclaimer");

        verify(dryingObservationRepository).deleteByBatchId(20L);
        verify(dryingObservationRepository).saveAll(any());
        verify(auditEventService).record(eq(operatorAuth), eq("KINETICS_MODEL_FIT_RUN"), eq(20L), any());
    }

    @Test
    void fitBatchKinetics_onPassedBatch_throws409ConflictWithoutCallingMlEngine() {
        dryingBatch.setStatus(BatchStatus.PASSED);
        when(foodBatchRepository.findWithDetailsById(20L)).thenReturn(Optional.of(dryingBatch));

        assertThatThrownBy(() -> kineticsService.fitBatchKinetics(20L, "ginger", null, null, operatorAuth))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(be.getErrorCode()).isEqualTo("INVALID_STATE_TRANSITION");
                });

        verify(mlEngineClient, never()).fitKinetics(any());
    }

    @Test
    void fitBatchKinetics_withBothPresetAndFile_throws400BadRequest() {
        when(foodBatchRepository.findWithDetailsById(20L)).thenReturn(Optional.of(dryingBatch));
        MockMultipartFile file = new MockMultipartFile("file", "test.csv", "text/csv", "time_min,weight_g\n".getBytes());

        assertThatThrownBy(() -> kineticsService.fitBatchKinetics(20L, "ginger", file, null, operatorAuth))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(be.getErrorCode()).isEqualTo("INVALID_KINETICS_INPUT");
                });
    }

    @Test
    void fitBatchKinetics_whenMlEngineUnavailable_propagates503WithoutSavingPartialRun() {
        PresetDatasetInfo info = new PresetDatasetInfo(
                "ginger", "Ginger", "Ginger Slices", "10.17632/zkvb73tn79.2", "DEMO", "ginger.csv"
        );
        when(foodBatchRepository.findWithDetailsById(20L)).thenReturn(Optional.of(dryingBatch));
        when(presetDatasetLoader.getPresetInfo("ginger")).thenReturn(info);
        when(presetDatasetLoader.loadObservations("ginger")).thenReturn(List.of(
                new DryingObservationDto(BigDecimal.ZERO, BigDecimal.ONE, null, null)
        ));
        when(mlEngineClient.fitKinetics(any())).thenThrow(new BusinessException(
                HttpStatus.SERVICE_UNAVAILABLE, "ML_ENGINE_UNAVAILABLE", "Unavailable"
        ));

        assertThatThrownBy(() -> kineticsService.fitBatchKinetics(20L, "ginger", null, null, operatorAuth))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));

        verify(kineticsModelRunRepository, never()).save(any());
        verify(auditEventService, never()).record(any(Authentication.class), any(), any(), any());
    }
}
