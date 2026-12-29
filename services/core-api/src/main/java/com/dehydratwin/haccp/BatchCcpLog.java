package com.dehydratwin.haccp;

import com.dehydratwin.auth.User;
import com.dehydratwin.batch.FoodBatch;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "batch_ccp_logs")
public class BatchCcpLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private FoodBatch batch;

    @Column(name = "measured_aw", nullable = false, precision = 6, scale = 4)
    private BigDecimal measuredAw;

    @Column(name = "measured_temp_c", precision = 10, scale = 4)
    private BigDecimal measuredTempC;

    @Column(name = "limit_aw", nullable = false, precision = 6, scale = 4)
    private BigDecimal limitAw;

    @Column(name = "is_compliant", nullable = false)
    private boolean compliant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public BatchCcpLog() {
    }

    public BatchCcpLog(
            FoodBatch batch,
            BigDecimal measuredAw,
            BigDecimal measuredTempC,
            BigDecimal limitAw,
            boolean compliant,
            User recordedBy
    ) {
        this.batch = batch;
        this.measuredAw = measuredAw;
        this.measuredTempC = measuredTempC;
        this.limitAw = limitAw;
        this.compliant = compliant;
        this.recordedBy = recordedBy;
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

    public BigDecimal getMeasuredAw() {
        return measuredAw;
    }

    public BigDecimal getMeasuredTempC() {
        return measuredTempC;
    }

    public BigDecimal getLimitAw() {
        return limitAw;
    }

    public boolean isCompliant() {
        return compliant;
    }

    public User getRecordedBy() {
        return recordedBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
