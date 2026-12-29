package com.dehydratwin.haccp;

import com.dehydratwin.auth.User;
import com.dehydratwin.auth.UserRepository;
import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.FoodBatch;
import com.dehydratwin.batch.FoodBatchRepository;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.dto.BatchApprovalRequest;
import com.dehydratwin.haccp.dto.CcpCheckRequest;
import com.dehydratwin.haccp.dto.CcpLogResponse;
import com.dehydratwin.haccp.dto.CorrectiveActionRequest;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class HaccpService {

    private final FoodBatchRepository foodBatchRepository;
    private final BatchCcpLogRepository batchCcpLogRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final UserRepository userRepository;
    private final AuditEventService auditEventService;

    public HaccpService(
            FoodBatchRepository foodBatchRepository,
            BatchCcpLogRepository batchCcpLogRepository,
            CorrectiveActionRepository correctiveActionRepository,
            UserRepository userRepository,
            AuditEventService auditEventService
    ) {
        this.foodBatchRepository = foodBatchRepository;
        this.batchCcpLogRepository = batchCcpLogRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.userRepository = userRepository;
        this.auditEventService = auditEventService;
    }

    @Transactional
    public CcpLogResponse recordCcpCheck(Long batchId, CcpCheckRequest request, Authentication authentication) {
        FoodBatch batch = findBatchOrThrow(batchId);
        if (batch.getStatus() != BatchStatus.QA_CHECK) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "CCP water activity check requires batch in QA_CHECK status (current: " + batch.getStatus() + ")"
            );
        }

        User actor = findUserOrThrow(authentication.getName());
        BigDecimal limitAw = batch.getFoodProfile().getTargetAwMax();
        BigDecimal measuredAw = request.measuredAw();
        boolean compliant = measuredAw.compareTo(limitAw) <= 0;

        BatchCcpLog savedLog = batchCcpLogRepository.save(new BatchCcpLog(
                batch,
                measuredAw,
                request.measuredTempC(),
                limitAw,
                compliant,
                actor
        ));

        BatchStatus nextStatus = compliant ? BatchStatus.PASSED : BatchStatus.HOLD;
        batch.getStatus().assertSystemTransitionAllowed(nextStatus);
        batch.setStatus(nextStatus);
        foodBatchRepository.save(batch);

        if (compliant) {
            auditEventService.record(
                    actor,
                    "CCP_CHECK_PASSED",
                    batch.getId(),
                    "CCP check compliant for batch " + batch.getBatchCode()
                            + " (measuredAw=" + measuredAw + " <= limitAw=" + limitAw + "); status -> PASSED"
            );
        } else {
            auditEventService.record(
                    actor,
                    "CCP_BREACH_HOLD",
                    batch.getId(),
                    "CCP breach on batch " + batch.getBatchCode()
                            + " (measuredAw=" + measuredAw + " > limitAw=" + limitAw + "); auto-transitioned to HOLD"
            );
        }

        return CcpLogResponse.from(savedLog, nextStatus);
    }

    @Transactional
    public CorrectiveActionResponse submitCorrectiveAction(
            Long batchId,
            CorrectiveActionRequest request,
            Authentication authentication
    ) {
        FoodBatch batch = findBatchOrThrow(batchId);
        if (batch.getStatus() != BatchStatus.HOLD) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Corrective actions can only be submitted when batch is in HOLD status (current: "
                            + batch.getStatus() + ")"
            );
        }

        BatchCcpLog targetCcpLog = resolveNonCompliantCcpLog(batchId, request.ccpLogId());
        User submitter = findUserOrThrow(authentication.getName());

        CorrectiveAction savedCa = correctiveActionRepository.save(new CorrectiveAction(
                batch,
                targetCcpLog,
                request.actionTaken().trim(),
                request.retestAw(),
                submitter,
                CorrectiveActionStatus.SUBMITTED
        ));

        auditEventService.record(
                submitter,
                "CORRECTIVE_ACTION_SUBMITTED",
                batch.getId(),
                "Submitted corrective action (id=" + savedCa.getId() + ", retestAw=" + savedCa.getRetestAw()
                        + ") for batch " + batch.getBatchCode()
        );

        return CorrectiveActionResponse.from(savedCa, batch.getStatus());
    }

    @Transactional
    public CorrectiveActionResponse approveOrRejectBatch(
            Long batchId,
            BatchApprovalRequest request,
            Authentication authentication
    ) {
        BatchStatus decision = request.decision();
        if (decision != BatchStatus.PASSED && decision != BatchStatus.REJECTED) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_APPROVAL_DECISION",
                    "Approval decision must be either PASSED or REJECTED"
            );
        }

        FoodBatch batch = findBatchOrThrow(batchId);
        if (batch.getStatus() != BatchStatus.HOLD) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Only batches in HOLD status can be approved or rejected (current: " + batch.getStatus() + ")"
            );
        }

        CorrectiveAction ca = resolveSubmittedCorrectiveAction(batchId, request.correctiveActionId());

        if (decision == BatchStatus.PASSED) {
            BigDecimal retestAw = ca.getRetestAw();
            BigDecimal limitAw = ca.getCcpLog().getLimitAw();
            if (retestAw == null) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "RETEST_AW_REQUIRED",
                        "A verified retestAw reading is required before approving a HOLD batch to PASSED"
                );
            }
            if (retestAw.compareTo(limitAw) > 0) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "RETEST_AW_NOT_COMPLIANT",
                        "Cannot approve batch to PASSED: retestAw (" + retestAw
                                + ") exceeds critical limit (" + limitAw + ")"
                );
            }
        }

        User admin = findUserOrThrow(authentication.getName());
        ca.setApprovedBy(admin);
        ca.setStatus(decision == BatchStatus.PASSED
                ? CorrectiveActionStatus.APPROVED
                : CorrectiveActionStatus.REJECTED);
        CorrectiveAction savedCa = correctiveActionRepository.save(ca);

        batch.getStatus().assertSystemTransitionAllowed(decision);
        batch.setStatus(decision);
        foodBatchRepository.save(batch);

        String eventType = decision == BatchStatus.PASSED ? "BATCH_APPROVED" : "BATCH_REJECTED";
        auditEventService.record(
                admin,
                eventType,
                batch.getId(),
                "Admin " + admin.getEmail() + " " + (decision == BatchStatus.PASSED ? "approved" : "rejected")
                        + " HOLD batch " + batch.getBatchCode()
                        + " via correctiveActionId=" + savedCa.getId()
                        + " (retestAw=" + savedCa.getRetestAw() + ") -> " + decision
        );

        return CorrectiveActionResponse.from(savedCa, decision);
    }

    private BatchCcpLog resolveNonCompliantCcpLog(Long batchId, Long ccpLogId) {
        if (ccpLogId != null) {
            BatchCcpLog log = batchCcpLogRepository.findById(ccpLogId)
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.NOT_FOUND,
                            "CCP_LOG_NOT_FOUND",
                            "CCP log not found for id=" + ccpLogId
                    ));
            if (!log.getBatch().getId().equals(batchId)) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "CCP_LOG_BATCH_MISMATCH",
                        "CCP log id=" + ccpLogId + " does not belong to batch id=" + batchId
                );
            }
            if (log.isCompliant()) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "CCP_LOG_ALREADY_COMPLIANT",
                        "Corrective action cannot reference an already-compliant CCP log"
                );
            }
            return log;
        }

        return batchCcpLogRepository.findFirstByBatchIdAndCompliantFalseOrderByCreatedAtDescIdDesc(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        "NON_COMPLIANT_CCP_LOG_REQUIRED",
                        "No non-compliant CCP log found for batch id=" + batchId
                ));
    }

    private CorrectiveAction resolveSubmittedCorrectiveAction(Long batchId, Long correctiveActionId) {
        if (correctiveActionId != null) {
            CorrectiveAction ca = correctiveActionRepository.findWithDetailsById(correctiveActionId)
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.NOT_FOUND,
                            "CORRECTIVE_ACTION_NOT_FOUND",
                            "Corrective action not found for id=" + correctiveActionId
                    ));
            if (!ca.getBatch().getId().equals(batchId)) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "CORRECTIVE_ACTION_BATCH_MISMATCH",
                        "Corrective action id=" + correctiveActionId + " does not belong to batch id=" + batchId
                );
            }
            if (ca.getStatus() != CorrectiveActionStatus.SUBMITTED) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "CORRECTIVE_ACTION_ALREADY_RESOLVED",
                        "Corrective action id=" + correctiveActionId + " is already " + ca.getStatus()
                );
            }
            return ca;
        }

        return correctiveActionRepository
                .findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(batchId, CorrectiveActionStatus.SUBMITTED)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.CONFLICT,
                        "CORRECTIVE_ACTION_REQUIRED",
                        "A SUBMITTED corrective action is required before approving or rejecting a HOLD batch"
                ));
    }

    private FoodBatch findBatchOrThrow(Long batchId) {
        return foodBatchRepository.findWithDetailsById(batchId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "BATCH_NOT_FOUND",
                        "Food batch not found for id=" + batchId
                ));
    }

    private User findUserOrThrow(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "Authenticated user not found"
                ));
    }
}
