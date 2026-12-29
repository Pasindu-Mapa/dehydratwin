package com.dehydratwin.kinetics;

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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "kinetics_model_runs")
public class KineticsModelRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private FoodBatch batch;

    @Column(name = "best_model", nullable = false, length = 60)
    private String bestModel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "params_jsonb", nullable = false, columnDefinition = "jsonb")
    private String paramsJsonb;

    @Column(name = "r2", nullable = false, precision = 10, scale = 6)
    private BigDecimal r2;

    @Column(name = "rmse", nullable = false, precision = 10, scale = 6)
    private BigDecimal rmse;

    @Column(name = "mae", nullable = false, precision = 10, scale = 6)
    private BigDecimal mae;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "schedule_jsonb", nullable = false, columnDefinition = "jsonb")
    private String scheduleJsonb;

    @Column(name = "est_cost_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal estCostLkr;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public KineticsModelRun() {
    }

    public KineticsModelRun(
            FoodBatch batch,
            String bestModel,
            String paramsJsonb,
            BigDecimal r2,
            BigDecimal rmse,
            BigDecimal mae,
            String scheduleJsonb,
            BigDecimal estCostLkr
    ) {
        this.batch = batch;
        this.bestModel = bestModel;
        this.paramsJsonb = paramsJsonb;
        this.r2 = r2;
        this.rmse = rmse;
        this.mae = mae;
        this.scheduleJsonb = scheduleJsonb;
        this.estCostLkr = estCostLkr;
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

    public String getBestModel() {
        return bestModel;
    }

    public String getParamsJsonb() {
        return paramsJsonb;
    }

    public BigDecimal getR2() {
        return r2;
    }

    public BigDecimal getRmse() {
        return rmse;
    }

    public BigDecimal getMae() {
        return mae;
    }

    public String getScheduleJsonb() {
        return scheduleJsonb;
    }

    public BigDecimal getEstCostLkr() {
        return estCostLkr;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
