package com.dehydratwin.batch;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FoodBatchRepository extends JpaRepository<FoodBatch, Long> {

    @EntityGraph(attributePaths = {"foodProfile", "machine", "createdBy"})
    List<FoodBatch> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"foodProfile", "machine", "createdBy"})
    List<FoodBatch> findByStatusOrderByCreatedAtDesc(BatchStatus status);

    @EntityGraph(attributePaths = {"foodProfile", "machine", "createdBy"})
    Optional<FoodBatch> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"foodProfile", "machine"})
    Optional<FoodBatch> findByQrToken(String qrToken);

    boolean existsByBatchCode(String batchCode);

    boolean existsByQrToken(String qrToken);
}
