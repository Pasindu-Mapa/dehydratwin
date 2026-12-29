package com.dehydratwin.kinetics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KineticsModelRunRepository extends JpaRepository<KineticsModelRun, Long> {

    List<KineticsModelRun> findByBatchIdOrderByCreatedAtDescIdDesc(Long batchId);
}
