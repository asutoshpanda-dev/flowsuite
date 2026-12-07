package com.flowsuite.flowsuite.dto;

import com.flowsuite.flowsuite.model.AuditLog;
import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String action,
        String recordType,
        Long recordId,
        LocalDateTime createdAt) {

    public static AuditLogResponse from(AuditLog auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getActorUserId(),
                auditLog.getAction(),
                auditLog.getRecordType(),
                auditLog.getRecordId(),
                auditLog.getCreatedAt());
    }
}
