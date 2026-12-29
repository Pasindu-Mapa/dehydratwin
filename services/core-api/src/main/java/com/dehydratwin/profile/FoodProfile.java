package com.dehydratwin.profile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "food_profiles")
public class FoodProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 150)
    private String name;

    @Column(name = "category", nullable = false, length = 80)
    private String category;

    @Column(name = "target_aw_max", nullable = false, precision = 6, scale = 4)
    private BigDecimal targetAwMax;

    @Column(name = "max_safe_temp_c", nullable = false, precision = 10, scale = 4)
    private BigDecimal maxSafeTempC;

    public FoodProfile() {
    }

    public FoodProfile(
            String name,
            String category,
            BigDecimal targetAwMax,
            BigDecimal maxSafeTempC
    ) {
        this.name = name;
        this.category = category;
        this.targetAwMax = targetAwMax;
        this.maxSafeTempC = maxSafeTempC;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getTargetAwMax() {
        return targetAwMax;
    }

    public void setTargetAwMax(BigDecimal targetAwMax) {
        this.targetAwMax = targetAwMax;
    }

    public BigDecimal getMaxSafeTempC() {
        return maxSafeTempC;
    }

    public void setMaxSafeTempC(BigDecimal maxSafeTempC) {
        this.maxSafeTempC = maxSafeTempC;
    }
}
