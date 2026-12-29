package com.dehydratwin.haccp;

import com.dehydratwin.auth.User;
import com.dehydratwin.batch.FoodBatch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "corrective_actions")
public class CorrectiveAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private FoodBatch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ccp_log_id", nullable = false)
    private BatchCcpLog ccpLog;

    @Column(name = "action_taken", nullable = false, columnDefinition = "text")
    private String actionTaken;

    @Column(name = "retest_aw", precision = 6, scale = 4)
    private BigDecimal retestAw;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by", nullable = false)
    private User submittedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CorrectiveActionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public CorrectiveAction() {
    }

    public CorrectiveAction(
            FoodBatch batch,
            BatchCcpLog ccpLog,
            String actionTaken,
            BigDecimal retestAw,
            User submittedBy,
            CorrectiveActionStatus status
    ) {
        this.batch = batch;
        this.ccpLog = ccpLog;
        this.actionTaken = actionTaken;
        this.retestAw = retestAw;
        this.submittedBy = submittedBy;
        this.status = status;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = OffsetDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FoodBatch getBatch() {
        return batch;
    }

    public BatchCcpLog getCcpLog() {
        return ccpLog;
    }

    public String getActionTaken() {
        return actionTaken;
    }

    public BigDecimal getRetestAw() {
        return retestAw;
    }

    public User getSubmittedBy() {
        return submittedBy;
    }

    public User getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(User approvedBy) {
        this.approvedBy = approvedBy;
    }

    public CorrectiveActionStatus getStatus() {
        return status;
    }

    public void setStatus(CorrectiveActionStatus status) {
        this.status = status;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
