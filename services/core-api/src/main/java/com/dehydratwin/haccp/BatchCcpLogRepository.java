package com.dehydratwin.haccp;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchCcpLogRepository extends JpaRepository<BatchCcpLog, Long> {

    @EntityGraph(attributePaths = {"recordedBy"})
    List<BatchCcpLog> findByBatchIdOrderByCreatedAtDescIdDesc(Long batchId);

    Optional<BatchCcpLog> findFirstByBatchIdAndCompliantFalseOrderByCreatedAtDescIdDesc(Long batchId);
}
