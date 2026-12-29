package com.dehydratwin.kinetics;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DryingObservationRepository extends JpaRepository<DryingObservation, Long> {

    List<DryingObservation> findByBatchIdOrderByTimeMinAsc(Long batchId);

    void deleteByBatchId(Long batchId);
}
