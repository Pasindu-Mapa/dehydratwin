package com.dehydratwin.haccp;

import com.dehydratwin.auth.Role;
import com.dehydratwin.auth.User;
import com.dehydratwin.auth.UserRepository;
import com.dehydratwin.batch.BatchStatus;
import com.dehydratwin.batch.FoodBatch;
import com.dehydratwin.batch.FoodBatchRepository;
import com.dehydratwin.common.BusinessException;
import com.dehydratwin.haccp.dto.BatchApprovalRequest;
import com.dehydratwin.haccp.dto.CcpCheckRequest;
import com.dehydratwin.haccp.dto.CcpLogResponse;
import com.dehydratwin.haccp.dto.CorrectiveActionResponse;
import com.dehydratwin.profile.FoodProfile;
import com.dehydratwin.profile.MachineProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HaccpServiceTest {

    @Mock
    private FoodBatchRepository foodBatchRepository;

    @Mock
    private BatchCcpLogRepository batchCcpLogRepository;

    @Mock
    private CorrectiveActionRepository correctiveActionRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditEventService auditEventService;

    private HaccpService haccpService;

    private User operator;
    private User admin;
    private FoodProfile ginger;
    private MachineProfile dryer;

    @BeforeEach
    void setUp() {
        haccpService = new HaccpService(
                foodBatchRepository,
                batchCcpLogRepository,
                correctiveActionRepository,
                userRepository,
                auditEventService
        );

        operator = new User("operator@dehydratwin.local", "hash", "Operator", Role.OPERATOR);
        operator.setId(2L);

        admin = new User("admin@dehydratwin.local", "hash", "Owner Admin", Role.OWNER_ADMIN);
        admin.setId(1L);

        ginger = new FoodProfile("Ginger Slices", "VEGETABLE_SPICE", new BigDecimal("0.6000"), new BigDecimal("65.0000"));
        ginger.setId(1L);

        dryer = new MachineProfile("Cabinet Tray Dryer A", "ELECTRIC_TRAY_DRYER", 12,
                new BigDecimal("80.0000"), new BigDecimal("2.5000"), new BigDecimal("45.00"));
        dryer.setId(1L);
    }

    @Test
    void tc02_ccpCheckWithBreachedAw_automaticallyTransitionsBatchToHoldAndAudits() {
        FoodBatch batch = new FoodBatch("BTH-20261229-AA11BB", ginger, dryer,
                BatchStatus.QA_CHECK, new BigDecimal("15.0000"), "qr123", operator);
        batch.setId(10L);

        when(foodBatchRepository.findWithDetailsById(10L)).thenReturn(Optional.of(batch));
        when(userRepository.findByEmailIgnoreCase("operator@dehydratwin.local")).thenReturn(Optional.of(operator));
        when(batchCcpLogRepository.save(any(BatchCcpLog.class))).thenAnswer(inv -> {
            BatchCcpLog log = inv.getArgument(0);
            log.setId(100L);
            log.setCreatedAt(OffsetDateTime.now());
            return log;
        });

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "operator@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"))
        );

        CcpLogResponse result = haccpService.recordCcpCheck(
                10L,
                new CcpCheckRequest(new BigDecimal("0.72"), new BigDecimal("58.5")),
                auth
        );

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.resultingBatchStatus()).isEqualTo(BatchStatus.HOLD);
        assertThat(batch.getStatus()).isEqualTo(BatchStatus.HOLD);
        verify(auditEventService).record(eq(operator), eq("CCP_BREACH_HOLD"), eq(10L), any());
    }

    @Test
    void ccpCheckAtExactBoundaryWithDifferentScale_isCompliantAndPassesBatch() {
        FoodBatch batch = new FoodBatch("BTH-20261229-CC22DD", ginger, dryer,
                BatchStatus.QA_CHECK, new BigDecimal("12.0000"), "qr456", operator);
        batch.setId(11L);

        when(foodBatchRepository.findWithDetailsById(11L)).thenReturn(Optional.of(batch));
        when(userRepository.findByEmailIgnoreCase("operator@dehydratwin.local")).thenReturn(Optional.of(operator));
        when(batchCcpLogRepository.save(any(BatchCcpLog.class))).thenAnswer(inv -> {
            BatchCcpLog log = inv.getArgument(0);
            log.setId(101L);
            log.setCreatedAt(OffsetDateTime.now());
            return log;
        });

        Authentication auth = new UsernamePasswordAuthenticationToken(
                "operator@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OPERATOR"))
        );

        // 0.60 vs 0.6000 must compare equal via compareTo()
        CcpLogResponse result = haccpService.recordCcpCheck(
                11L,
                new CcpCheckRequest(new BigDecimal("0.60"), new BigDecimal("60.0")),
                auth
        );

        assertThat(result.isCompliant()).isTrue();
        assertThat(result.resultingBatchStatus()).isEqualTo(BatchStatus.PASSED);
        assertThat(batch.getStatus()).isEqualTo(BatchStatus.PASSED);
        verify(auditEventService).record(eq(operator), eq("CCP_CHECK_PASSED"), eq(11L), any());
    }

    @Test
    void approveHoldBatch_withoutCorrectiveAction_throwsConflict() {
        FoodBatch batch = new FoodBatch("BTH-20261229-EE33FF", ginger, dryer,
                BatchStatus.HOLD, new BigDecimal("15.0000"), "qr789", operator);
        batch.setId(12L);

        when(foodBatchRepository.findWithDetailsById(12L)).thenReturn(Optional.of(batch));
        when(correctiveActionRepository.findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(
                12L, CorrectiveActionStatus.SUBMITTED)).thenReturn(Optional.empty());

        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OWNER_ADMIN"))
        );

        assertThatThrownBy(() -> haccpService.approveOrRejectBatch(
                12L, new BatchApprovalRequest(BatchStatus.PASSED, null), adminAuth))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(be.getErrorCode()).isEqualTo("CORRECTIVE_ACTION_REQUIRED");
                });
    }

    @Test
    void approveHoldBatch_withNonCompliantRetestAw_throwsConflict() {
        FoodBatch batch = new FoodBatch("BTH-20261229-FF44AA", ginger, dryer,
                BatchStatus.HOLD, new BigDecimal("15.0000"), "qr999", operator);
        batch.setId(13L);

        BatchCcpLog breachedLog = new BatchCcpLog(batch, new BigDecimal("0.7200"),
                new BigDecimal("58.0"), new BigDecimal("0.6000"), false, operator);
        breachedLog.setId(201L);

        CorrectiveAction badRetestCa = new CorrectiveAction(
                batch, breachedLog, "Re-dried for 30 mins", new BigDecimal("0.6400"),
                operator, CorrectiveActionStatus.SUBMITTED
        );
        badRetestCa.setId(301L);

        when(foodBatchRepository.findWithDetailsById(13L)).thenReturn(Optional.of(batch));
        when(correctiveActionRepository.findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(
                13L, CorrectiveActionStatus.SUBMITTED)).thenReturn(Optional.of(badRetestCa));

        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OWNER_ADMIN"))
        );

        assertThatThrownBy(() -> haccpService.approveOrRejectBatch(
                13L, new BatchApprovalRequest(BatchStatus.PASSED, null), adminAuth))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(be.getErrorCode()).isEqualTo("RETEST_AW_NOT_COMPLIANT");
                });
    }

    @Test
    void approveHoldBatch_withCompliantRetestAw_passesBatchAndMarksCaApproved() {
        FoodBatch batch = new FoodBatch("BTH-20261229-AB55CD", ginger, dryer,
                BatchStatus.HOLD, new BigDecimal("15.0000"), "qr555", operator);
        batch.setId(14L);

        BatchCcpLog breachedLog = new BatchCcpLog(batch, new BigDecimal("0.7200"),
                new BigDecimal("58.0"), new BigDecimal("0.6000"), false, operator);
        breachedLog.setId(202L);

        CorrectiveAction goodCa = new CorrectiveAction(
                batch, breachedLog, "Extended Stage 3 finish for 45 mins at 55C",
                new BigDecimal("0.5600"), operator, CorrectiveActionStatus.SUBMITTED
        );
        goodCa.setId(302L);
        goodCa.setCreatedAt(OffsetDateTime.now());

        when(foodBatchRepository.findWithDetailsById(14L)).thenReturn(Optional.of(batch));
        when(correctiveActionRepository.findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(
                14L, CorrectiveActionStatus.SUBMITTED)).thenReturn(Optional.of(goodCa));
        when(userRepository.findByEmailIgnoreCase("admin@dehydratwin.local")).thenReturn(Optional.of(admin));
        when(correctiveActionRepository.save(any(CorrectiveAction.class))).thenAnswer(inv -> inv.getArgument(0));

        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin@dehydratwin.local", null, List.of(new SimpleGrantedAuthority("ROLE_OWNER_ADMIN"))
        );

        CorrectiveActionResponse resolved = haccpService.approveOrRejectBatch(
                14L, new BatchApprovalRequest(BatchStatus.PASSED, null), adminAuth
        );

        assertThat(resolved.status()).isEqualTo(CorrectiveActionStatus.APPROVED);
        assertThat(resolved.approvedByEmail()).isEqualTo("admin@dehydratwin.local");
        assertThat(resolved.currentBatchStatus()).isEqualTo(BatchStatus.PASSED);
        assertThat(batch.getStatus()).isEqualTo(BatchStatus.PASSED);
        verify(auditEventService).record(eq(admin), eq("BATCH_APPROVED"), eq(14L), any());
    }
}
