package com.dehydratwin.haccp;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CorrectiveActionRepository extends JpaRepository<CorrectiveAction, Long> {

    @EntityGraph(attributePaths = {"submittedBy", "approvedBy", "ccpLog"})
    List<CorrectiveAction> findByBatchIdOrderByCreatedAtDescIdDesc(Long batchId);

    @EntityGraph(attributePaths = {"ccpLog", "submittedBy", "approvedBy"})
    Optional<CorrectiveAction> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"ccpLog", "submittedBy", "approvedBy"})
    Optional<CorrectiveAction> findFirstByBatchIdAndStatusOrderByCreatedAtDescIdDesc(
            Long batchId,
            CorrectiveActionStatus status
    );
}
