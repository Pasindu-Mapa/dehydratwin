package com.dehydratwin.kinetics;

import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.FoodBatch;
import com.dehydratwin.batch.FoodBatchRepository;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.AuditEventService;
import com.dehydratwin.kinetics.dto.BatchKineticsHistoryResponse;
import com.dehydratwin.kinetics.dto.DryingObservationDto;
import com.dehydratwin.kinetics.dto.KineticsRunResponse;
import com.dehydratwin.kinetics.dto.MlKineticsRequest;
import com.dehydratwin.kinetics.dto.MlKineticsResponse;
import com.dehydratwin.kinetics.dto.PresetDatasetInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class KineticsService {

    private static final BigDecimal DEFAULT_TARGET_MR = new BigDecimal("0.10");

    private final FoodBatchRepository foodBatchRepository;
    private final DryingObservationRepository dryingObservationRepository;
    private final KineticsModelRunRepository kineticsModelRunRepository;
    private final CsvObservationParser csvObservationParser;
    private final PresetDatasetLoader presetDatasetLoader;
    private final MlEngineClient mlEngineClient;
    private final AuditEventService auditEventService;
    private final ObjectMapper objectMapper;

    public KineticsService(
            FoodBatchRepository foodBatchRepository,
            DryingObservationRepository dryingObservationRepository,
            KineticsModelRunRepository kineticsModelRunRepository,
            CsvObservationParser csvObservationParser,
            PresetDatasetLoader presetDatasetLoader,
            MlEngineClient mlEngineClient,
            AuditEventService auditEventService,
            ObjectMapper objectMapper
    ) {
        this.foodBatchRepository = foodBatchRepository;
        this.dryingObservationRepository = dryingObservationRepository;
        this.kineticsModelRunRepository = kineticsModelRunRepository;
        this.csvObservationParser = csvObservationParser;
        this.presetDatasetLoader = presetDatasetLoader;
        this.mlEngineClient = mlEngineClient;
        this.auditEventService = auditEventService;
        this.objectMapper = objectMapper;
    }

    public List<PresetDatasetInfo> listPresets() {
        return presetDatasetLoader.listPresets();
    }

    @Transactional
    public KineticsRunResponse fitBatchKinetics(
            Long batchId,
            String preset,
            MultipartFile file,
            BigDecimal targetMr,
            Authentication authentication
    ) {
        FoodBatch batch = findBatchOrThrow(batchId);
        if (batch.getStatus() == BatchStatus.PASSED || batch.getStatus() == BatchStatus.REJECTED) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Cannot run drying kinetics optimization on terminal batch in " + batch.getStatus() + " status"
            );
        }

        boolean hasPreset = StringUtils.hasText(preset);
        boolean hasFile = file != null && !file.isEmpty();

        if (hasPreset == hasFile) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_KINETICS_INPUT",
                    "Provide either a 'preset' key (ginger, beetroot, oyster_mushroom) OR a non-empty CSV 'file', not both"
            );
        }

        BigDecimal resolvedTargetMr = targetMr != null ? targetMr : DEFAULT_TARGET_MR;
        if (resolvedTargetMr.compareTo(BigDecimal.ZERO) <= 0
                || resolvedTargetMr.compareTo(BigDecimal.ONE) >= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_TARGET_MR",
                    "targetMr must lie strictly between 0 and 1"
            );
        }

        List<DryingObservationDto> observations;
        String datasetLabel;

        if (hasPreset) {
            PresetDatasetInfo presetInfo = presetDatasetLoader.getPresetInfo(preset);
            observations = presetDatasetLoader.loadObservations(presetInfo.key());
            datasetLabel = "preset:" + presetInfo.key();
        } else {
            try {
                observations = csvObservationParser.parse(file.getInputStream());
            } catch (IOException ex) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CSV", "Failed to read uploaded CSV file");
            }
            String originalName = StringUtils.hasText(file.getOriginalFilename())
                    ? file.getOriginalFilename().trim()
                    : "uploaded.csv";
            datasetLabel = "upload:" + originalName;
        }

        MlKineticsRequest mlRequest = new MlKineticsRequest(
                observations,
                batch.getMachine().getMaxTempC(),
                batch.getFoodProfile().getMaxSafeTempC(),
                batch.getMachine().getRatedPowerKw(),
                batch.getMachine().getElectricityRateLkrPerKwh(),
                resolvedTargetMr,
                datasetLabel
        );

        MlKineticsResponse mlResult = mlEngineClient.fitKinetics(mlRequest);

        // Replace current observation series for this batch & append a new immutable model run
        dryingObservationRepository.deleteByBatchId(batch.getId());
        dryingObservationRepository.flush();

        List<DryingObservation> entities = observations.stream()
                .map(dto -> new DryingObservation(
                        batch,
                        dto.timeMin(),
                        dto.moistureRatio(),
                        dto.weightG(),
                        dto.tempC()
                ))
                .toList();
        dryingObservationRepository.saveAll(entities);

        String paramsJson = buildParamsJson(mlResult);
        String scheduleJson = buildScheduleJson(mlResult);

        KineticsModelRun savedRun = kineticsModelRunRepository.save(new KineticsModelRun(
                batch,
                mlResult.bestModel(),
                paramsJson,
                mlResult.r2(),
                mlResult.rmse(),
                mlResult.mae(),
                scheduleJson,
                mlResult.estCostLkr()
        ));

        auditEventService.record(
                authentication,
                "KINETICS_MODEL_FIT_RUN",
                batch.getId(),
                "Ran kinetics curve fit (" + datasetLabel + ") for batch " + batch.getBatchCode()
                        + ": bestModel=" + savedRun.getBestModel()
                        + ", R2=" + savedRun.getR2()
                        + ", RMSE=" + savedRun.getRmse()
                        + ", estCostLkr=" + savedRun.getEstCostLkr()
        );

        return KineticsRunResponse.from(savedRun, objectMapper);
    }

    @Transactional(readOnly = true)
    public BatchKineticsHistoryResponse getBatchKineticsHistory(Long batchId) {
        FoodBatch batch = findBatchOrThrow(batchId);

        List<DryingObservationDto> observations = dryingObservationRepository
                .findByBatchIdOrderByTimeMinAsc(batchId)
                .stream()
                .map(DryingObservationDto::from)
                .toList();

        List<KineticsRunResponse> runs = kineticsModelRunRepository
                .findByBatchIdOrderByCreatedAtDescIdDesc(batchId)
                .stream()
                .map(run -> KineticsRunResponse.from(run, objectMapper))
                .toList();

        return new BatchKineticsHistoryResponse(
                batch.getId(),
                batch.getBatchCode(),
                observations,
                runs
        );
    }

    private String buildParamsJson(MlKineticsResponse mlResult) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("bestParams", mlResult.bestParams());
            payload.put("moistureRatioSource", mlResult.moistureRatioSource());
            payload.put("datasetLabel", mlResult.datasetLabel());
            payload.put("models", mlResult.models());
            payload.put("residuals", mlResult.residuals());
            payload.put("fittedCurve", mlResult.fittedCurve());
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize kinetics params JSONB", ex);
        }
    }

    private String buildScheduleJson(MlKineticsResponse mlResult) {
        try {
            if (mlResult.schedule() != null && mlResult.schedule().isObject()) {
                ObjectNode copy = ((ObjectNode) mlResult.schedule()).deepCopy();
                copy.put("disclaimer", mlResult.disclaimer());
                return objectMapper.writeValueAsString(copy);
            }
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("schedule", mlResult.schedule());
            fallback.put("disclaimer", mlResult.disclaimer());
            return objectMapper.writeValueAsString(fallback);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize kinetics schedule JSONB", ex);
        }
    }

    private FoodBatch findBatchOrThrow(Long batchId) {
        return foodBatchRepository.findWithDetailsById(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "BATCH_NOT_FOUND",
                        "Food batch not found for id=" + batchId
                ));
    }
}
