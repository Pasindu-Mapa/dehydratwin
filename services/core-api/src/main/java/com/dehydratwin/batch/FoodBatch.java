package com.dehydratwin.batch;

import com.dehydratwin.auth.User;
import com.dehydratwin.profile.FoodProfile;
import com.dehydratwin.profile.MachineProfile;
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
@Table(name = "food_batches")
public class FoodBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", nullable = false, unique = true, length = 60)
    private String batchCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_profile_id", nullable = false)
    private FoodProfile foodProfile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private MachineProfile machine;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private BatchStatus status;

    @Column(name = "batch_weight_kg", nullable = false, precision = 10, scale = 4)
    private BigDecimal batchWeightKg;

    @Column(name = "qr_token", nullable = false, unique = true, length = 100)
    private String qrToken;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public FoodBatch() {
    }

    public FoodBatch(
            String batchCode,
            FoodProfile foodProfile,
            MachineProfile machine,
            BatchStatus status,
            BigDecimal batchWeightKg,
            String qrToken,
            User createdBy
    ) {
        this.batchCode = batchCode;
        this.foodProfile = foodProfile;
        this.machine = machine;
        this.status = status;
        this.batchWeightKg = batchWeightKg;
        this.qrToken = qrToken;
        this.createdBy = createdBy;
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

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public FoodProfile getFoodProfile() {
        return foodProfile;
    }

    public void setFoodProfile(FoodProfile foodProfile) {
        this.foodProfile = foodProfile;
    }

    public MachineProfile getMachine() {
        return machine;
    }

    public void setMachine(MachineProfile machine) {
        this.machine = machine;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public void setStatus(BatchStatus status) {
        this.status = status;
    }

    public BigDecimal getBatchWeightKg() {
        return batchWeightKg;
    }

    public void setBatchWeightKg(BigDecimal batchWeightKg) {
        this.batchWeightKg = batchWeightKg;
    }

    public String getQrToken() {
        return qrToken;
    }

    public void setQrToken(String qrToken) {
        this.qrToken = qrToken;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
