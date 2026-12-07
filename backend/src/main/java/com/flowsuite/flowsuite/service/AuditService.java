package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.model.AuditLog;
import com.flowsuite.flowsuite.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    // No @Transactional here: this joins the caller's transaction,
    // so the audit row is saved only if the change itself is saved.
    public void record(Long workspaceId, Long actorUserId, String action, String recordType, Long recordId) {
        auditLogRepository.save(new AuditLog(workspaceId, actorUserId, action, recordType, recordId));
    }
}
