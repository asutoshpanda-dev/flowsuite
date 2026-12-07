package com.flowsuite.flowsuite.repository;

import com.flowsuite.flowsuite.model.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Newest first. The Pageable limits how many rows are loaded.
    List<AuditLog> findByWorkspaceIdOrderByIdDesc(Long workspaceId, Pageable pageable);
}
