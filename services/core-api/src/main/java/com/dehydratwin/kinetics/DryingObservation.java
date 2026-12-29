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
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "drying_observations")
public class DryingObservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private FoodBatch batch;

    @Column(name = "time_min", nullable = false, precision = 10, scale = 4)
    private BigDecimal timeMin;

    @Column(name = "moisture_ratio", precision = 10, scale = 6)
    private BigDecimal moistureRatio;

    @Column(name = "weight_g", precision = 12, scale = 4)
    private BigDecimal weightG;

    @Column(name = "temp_c", precision = 10, scale = 4)
    private BigDecimal tempC;

    public DryingObservation() {
    }

    public DryingObservation(
            FoodBatch batch,
            BigDecimal timeMin,
            BigDecimal moistureRatio,
            BigDecimal weightG,
            BigDecimal tempC
    ) {
        this.batch = batch;
        this.timeMin = timeMin;
        this.moistureRatio = moistureRatio;
        this.weightG = weightG;
        this.tempC = tempC;
    }

    public Long getId() {
        return id;
    }

    public FoodBatch getBatch() {
        return batch;
    }

    public BigDecimal getTimeMin() {
        return timeMin;
    }

    public BigDecimal getMoistureRatio() {
        return moistureRatio;
    }

    public BigDecimal getWeightG() {
        return weightG;
    }

    public BigDecimal getTempC() {
        return tempC;
    }
}
