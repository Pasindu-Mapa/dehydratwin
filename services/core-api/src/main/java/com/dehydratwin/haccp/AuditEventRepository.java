package com.dehydratwin.haccp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    List<AuditEvent> findAllByOrderByCreatedAtDesc();

    List<AuditEvent> findByBatchIdOrderByCreatedAtDesc(Long batchId);

    List<AuditEvent> findByEventTypeIgnoreCaseOrderByCreatedAtDesc(String eventType);

    List<AuditEvent> findByBatchIdAndEventTypeIgnoreCaseOrderByCreatedAtDesc(Long batchId, String eventType);
}
