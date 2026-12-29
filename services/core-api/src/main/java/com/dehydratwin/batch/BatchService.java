package com.dehydratwin.batch;

import com.dehydratwin.auth.User;
import com.dehydratwin.auth.UserRepository;
import com.dehydratwin.batch.dto.BatchDetailResponse;
import com.dehydratwin.batch.dto.BatchSummaryResponse;
import com.dehydratwin.batch.dto.CreateBatchRequest;
import com.dehydratwin.batch.dto.PublicTraceResponse;
import com.dehydratwin.batch.dto.UpdateBatchStatusRequest;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.AuditEventService;
import com.dehydratwin.haccp.BatchCcpLog;
import com.dehydratwin.haccp.BatchCcpLogRepository;
import com.dehydratwin.haccp.CorrectiveAction;
import com.dehydratwin.haccp.CorrectiveActionRepository;
import com.dehydratwin.haccp.CorrectiveActionStatus;
import com.dehydratwin.haccp.dto.CcpLogResponse;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import com.dehydratwin.kinetics.KineticsModelRunRepository;
import com.dehydratwin.kinetics.dto.KineticsRunResponse;
import com.dehydratwin.profile.FoodProfile;
import com.dehydratwin.profile.FoodProfileRepository;
import com.dehydratwin.profile.MachineProfile;
import com.dehydratwin.profile.MachineProfileRepository;
import com.dehydratwin.profile.dto.FoodProfileResponse;
import com.dehydratwin.profile.dto.MachineProfileResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
public class BatchService {

    private static final String PUBLIC_TRACE_DISCLAIMER =
            "Informational HACCP traceability summary. Final batch safety release requires verified Water Activity (aw) CCP compliance.";

    private final FoodBatchRepository foodBatchRepository;
    private final FoodProfileRepository foodProfileRepository;
    private final MachineProfileRepository machineProfileRepository;
    private final UserRepository userRepository;
    private final BatchCcpLogRepository batchCcpLogRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final KineticsModelRunRepository kineticsModelRunRepository;
    private final AuditEventService auditEventService;
    private final ObjectMapper objectMapper;
    private final SecureRandom secureRandom = new SecureRandom();

    public BatchService(
            FoodBatchRepository foodBatchRepository,
            FoodProfileRepository foodProfileRepository,
            MachineProfileRepository machineProfileRepository,
            UserRepository userRepository,
            BatchCcpLogRepository batchCcpLogRepository,
            CorrectiveActionRepository correctiveActionRepository,
            KineticsModelRunRepository kineticsModelRunRepository,
            AuditEventService auditEventService,
            ObjectMapper objectMapper
    ) {
        this.foodBatchRepository = foodBatchRepository;
        this.foodProfileRepository = foodProfileRepository;
        this.machineProfileRepository = machineProfileRepository;
        this.userRepository = userRepository;
        this.batchCcpLogRepository = batchCcpLogRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.kineticsModelRunRepository = kineticsModelRunRepository;
        this.auditEventService = auditEventService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<BatchSummaryResponse> listBatches(BatchStatus status) {
        List<FoodBatch> batches = status != null
                ? foodBatchRepository.findByStatusOrderByCreatedAtDesc(status)
                : foodBatchRepository.findAllByOrderByCreatedAtDesc();

        return batches.stream()
                .map(BatchSummaryResponse::from)
                .toList();
    }

    @Transactional
    public BatchSummaryResponse createBatch(CreateBatchRequest request, Authentication authentication) {
        User creator = findUserOrThrow(authentication.getName());

        FoodProfile food = foodProfileRepository.findById(request.foodProfileId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "FOOD_NOT_FOUND",
                        "Food profile not found for id=" + request.foodProfileId()
                ));

        MachineProfile machine = machineProfileRepository.findById(request.machineId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "MACHINE_NOT_FOUND",
                        "Machine profile not found for id=" + request.machineId()
                ));

        String batchCode = generateUniqueBatchCode();
        String qrToken = generateUniqueQrToken();

        FoodBatch batch = foodBatchRepository.save(new FoodBatch(
                batchCode,
                food,
                machine,
                BatchStatus.PLANNED,
                request.batchWeightKg(),
                qrToken,
                creator
        ));

        auditEventService.record(
                creator,
                "BATCH_CREATED",
                batch.getId(),
                "Created batch " + batch.getBatchCode() + " (" + food.getName()
                        + ", " + batch.getBatchWeightKg() + " kg) on '" + machine.getName() + "'"
        );

        return BatchSummaryResponse.from(batch);
    }

    @Transactional(readOnly = true)
    public BatchDetailResponse getBatchDetail(Long id) {
        FoodBatch batch = foodBatchRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "BATCH_NOT_FOUND",
                        "Food batch not found for id=" + id
                ));

        List<KineticsRunResponse> kineticsRuns = kineticsModelRunRepository
                .findByBatchIdOrderByCreatedAtDescIdDesc(id)
                .stream()
                .map(run -> KineticsRunResponse.from(run, objectMapper))
                .toList();

        List<CcpLogResponse> ccpLogs = batchCcpLogRepository
                .findByBatchIdOrderByCreatedAtDescIdDesc(id)
                .stream()
                .map(log -> CcpLogResponse.from(log, batch.getStatus()))
                .toList();

        List<CorrectiveActionResponse> correctiveActions = correctiveActionRepository
                .findByBatchIdOrderByCreatedAtDescIdDesc(id)
                .stream()
                .map(ca -> CorrectiveActionResponse.from(ca, batch.getStatus()))
                .toList();

        return new BatchDetailResponse(
                batch.getId(),
                batch.getBatchCode(),
                batch.getStatus(),
                batch.getBatchWeightKg(),
                batch.getQrToken(),
                FoodProfileResponse.from(batch.getFoodProfile()),
                MachineProfileResponse.from(batch.getMachine()),
                batch.getCreatedBy().getEmail(),
                batch.getCreatedBy().getFullName(),
                batch.getCreatedAt(),
                kineticsRuns,
                ccpLogs,
                correctiveActions,
                auditEventService.findEvents(id, null)
        );
    }

    @Transactional
    public BatchSummaryResponse updateManualStatus(
            Long id,
            UpdateBatchStatusRequest request,
            Authentication authentication
    ) {
        FoodBatch batch = foodBatchRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "BATCH_NOT_FOUND",
                        "Food batch not found for id=" + id
                ));

        BatchStatus previous = batch.getStatus();
        BatchStatus target = request.status();
        previous.assertManualTransitionAllowed(target);

        batch.setStatus(target);
        FoodBatch saved = foodBatchRepository.save(batch);

        auditEventService.record(
                authentication,
                "BATCH_STATUS_CHANGED",
                saved.getId(),
                "Batch " + saved.getBatchCode() + " transitioned from " + previous + " to " + target
        );

        return BatchSummaryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PublicTraceResponse getPublicTrace(String qrToken) {
        FoodBatch batch = foodBatchRepository.findByQrToken(qrToken)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "BATCH_NOT_FOUND",
                        "No batch found for the provided QR token"
                ));

        List<BatchCcpLog> ccpLogs = batchCcpLogRepository.findByBatchIdOrderByCreatedAtDescIdDesc(batch.getId());
        Optional<CorrectiveAction> approvedCa = correctiveActionRepository
                .findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(batch.getId(), CorrectiveActionStatus.APPROVED);

        BigDecimal latestAw = null;
        OffsetDateTime lastCheckedAt = null;
        Boolean isCompliant = null;

        if (approvedCa.isPresent() && approvedCa.get().getRetestAw() != null) {
            latestAw = approvedCa.get().getRetestAw();
            lastCheckedAt = approvedCa.get().getCreatedAt();
            isCompliant = batch.getStatus() == BatchStatus.PASSED;
        } else if (!ccpLogs.isEmpty()) {
            BatchCcpLog latestLog = ccpLogs.get(0);
            latestAw = latestLog.getMeasuredAw();
            lastCheckedAt = latestLog.getCreatedAt();
            isCompliant = latestLog.isCompliant();
        }

        return new PublicTraceResponse(
                batch.getBatchCode(),
                batch.getFoodProfile().getName(),
                batch.getFoodProfile().getCategory(),
                batch.getMachine().getName(),
                batch.getMachine().getDryerType(),
                batch.getStatus(),
                batch.getBatchWeightKg(),
                batch.getFoodProfile().getTargetAwMax(),
                latestAw,
                isCompliant,
                approvedCa.isPresent(),
                batch.getCreatedAt(),
                lastCheckedAt,
                PUBLIC_TRACE_DISCLAIMER
        );
    }

    private User findUserOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "Authenticated user not found"
                ));
    }

    private String generateUniqueBatchCode() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int attempt = 0; attempt < 10; attempt++) {
            byte[] bytes = new byte[3];
            secureRandom.nextBytes(bytes);
            String candidate = "BTH-" + datePart + "-" + HexFormat.of().withUpperCase().formatHex(bytes);
            if (!foodBatchRepository.existsByBatchCode(candidate)) {
                return candidate;
            }
        }
        throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "CODE_GENERATION_FAILED", "Failed to generate unique batch code");
    }

    private String generateUniqueQrToken() {
        for (int attempt = 0; attempt < 10; attempt++) {
            byte[] bytes = new byte[16];
            secureRandom.nextBytes(bytes);
            String candidate = HexFormat.of().formatHex(bytes);
            if (!foodBatchRepository.existsByQrToken(candidate)) {
                return candidate;
            }
        }
        throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "TOKEN_GENERATION_FAILED", "Failed to generate unique QR token");
    }
}
