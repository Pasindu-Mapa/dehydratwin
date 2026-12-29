package com.dehydratwin.batch;

import com.dehydratwin.common.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BatchStateMachineTest {

    @Test
    void tc01_plannedToPassed_throwsConflictBusinessException() {
        assertThatThrownBy(() -> BatchStatus.PLANNED.assertManualTransitionAllowed(BatchStatus.PASSED))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThatCode(() -> {
                        if (be.getStatus() != HttpStatus.CONFLICT
                                || !"INVALID_STATE_TRANSITION".equals(be.getErrorCode())) {
                            throw new AssertionError("Expected 409 INVALID_STATE_TRANSITION");
                        }
                    }).doesNotThrowAnyException();
                });

        assertThatThrownBy(() -> BatchStatus.PLANNED.assertSystemTransitionAllowed(BatchStatus.PASSED))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void manualOperationalTransitions_allowPlannedToDryingToQaCheckOnly() {
        assertThatCode(() -> {
            BatchStatus.PLANNED.assertManualTransitionAllowed(BatchStatus.DRYING);
            BatchStatus.DRYING.assertManualTransitionAllowed(BatchStatus.QA_CHECK);
        }).doesNotThrowAnyException();

        // Manual endpoint must never bypass CCP check or Admin approval
        assertThatThrownBy(() -> BatchStatus.QA_CHECK.assertManualTransitionAllowed(BatchStatus.PASSED))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> BatchStatus.HOLD.assertManualTransitionAllowed(BatchStatus.PASSED))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void terminalStates_disallowAllFurtherTransitions() {
        for (BatchStatus target : BatchStatus.values()) {
            assertThatThrownBy(() -> BatchStatus.PASSED.assertSystemTransitionAllowed(target))
                    .isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> BatchStatus.REJECTED.assertSystemTransitionAllowed(target))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
