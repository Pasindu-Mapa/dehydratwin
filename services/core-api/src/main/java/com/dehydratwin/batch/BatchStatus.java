package com.dehydratwin.batch;

import com.dehydratwin.common.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.EnumSet;
import java.util.Set;

public enum BatchStatus {
    PLANNED,
    DRYING,
    QA_CHECK,
    PASSED,
    HOLD,
    REJECTED;

    public Set<BatchStatus> allowedManualTransitions() {
        return switch (this) {
            case PLANNED -> EnumSet.of(DRYING);
            case DRYING -> EnumSet.of(QA_CHECK);
            case QA_CHECK, HOLD, PASSED, REJECTED -> EnumSet.noneOf(BatchStatus.class);
        };
    }

    public Set<BatchStatus> allowedSystemTransitions() {
        return switch (this) {
            case PLANNED -> EnumSet.of(DRYING);
            case DRYING -> EnumSet.of(QA_CHECK);
            case QA_CHECK -> EnumSet.of(PASSED, HOLD);
            case HOLD -> EnumSet.of(PASSED, REJECTED);
            case PASSED, REJECTED -> EnumSet.noneOf(BatchStatus.class);
        };
    }

    public boolean canManualTransitionTo(BatchStatus target) {
        return target != null && allowedManualTransitions().contains(target);
    }

    public boolean canSystemTransitionTo(BatchStatus target) {
        return target != null && allowedSystemTransitions().contains(target);
    }

    public void assertManualTransitionAllowed(BatchStatus target) {
        if (!canManualTransitionTo(target)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Manual batch transition from " + this + " to " + target
                            + " is not allowed (QA_CHECK/HOLD/PASSED/REJECTED require dedicated HACCP endpoints)"
            );
        }
    }

    public void assertSystemTransitionAllowed(BatchStatus target) {
        if (!canSystemTransitionTo(target)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "INVALID_STATE_TRANSITION",
                    "Batch transition from " + this + " to " + target + " is not permitted"
            );
        }
    }
}
