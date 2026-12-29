package com.dehydratwin.profile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "machine_profiles")
public class MachineProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 150)
    private String name;

    @Column(name = "dryer_type", nullable = false, length = 80)
    private String dryerType;

    @Column(name = "tray_count", nullable = false)
    private Integer trayCount;

    @Column(name = "max_temp_c", nullable = false, precision = 10, scale = 4)
    private BigDecimal maxTempC;

    @Column(name = "rated_power_kw", nullable = false, precision = 10, scale = 4)
    private BigDecimal ratedPowerKw;

    @Column(name = "electricity_rate_lkr_per_kwh", nullable = false, precision = 12, scale = 2)
    private BigDecimal electricityRateLkrPerKwh;

    public MachineProfile() {
    }

    public MachineProfile(
            String name,
            String dryerType,
            Integer trayCount,
            BigDecimal maxTempC,
            BigDecimal ratedPowerKw,
            BigDecimal electricityRateLkrPerKwh
    ) {
        this.name = name;
        this.dryerType = dryerType;
        this.trayCount = trayCount;
        this.maxTempC = maxTempC;
        this.ratedPowerKw = ratedPowerKw;
        this.electricityRateLkrPerKwh = electricityRateLkrPerKwh;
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

    public String getDryerType() {
        return dryerType;
    }

    public void setDryerType(String dryerType) {
        this.dryerType = dryerType;
    }

    public Integer getTrayCount() {
        return trayCount;
    }

    public void setTrayCount(Integer trayCount) {
        this.trayCount = trayCount;
    }

    public BigDecimal getMaxTempC() {
        return maxTempC;
    }

    public void setMaxTempC(BigDecimal maxTempC) {
        this.maxTempC = maxTempC;
    }

    public BigDecimal getRatedPowerKw() {
        return ratedPowerKw;
    }

    public void setRatedPowerKw(BigDecimal ratedPowerKw) {
        this.ratedPowerKw = ratedPowerKw;
    }

    public BigDecimal getElectricityRateLkrPerKwh() {
        return electricityRateLkrPerKwh;
    }

    public void setElectricityRateLkrPerKwh(BigDecimal electricityRateLkrPerKwh) {
        this.electricityRateLkrPerKwh = electricityRateLkrPerKwh;
    }
}
