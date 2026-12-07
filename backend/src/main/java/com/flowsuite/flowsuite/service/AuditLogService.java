package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.AuditLogResponse;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.repository.AuditLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

// Reads the audit log. AuditService is the one that writes it.
@Service
public class AuditLogService {

    private static final int MAX_LIMIT = 200;

    private final AuditLogRepository auditLogRepository;
    private final WorkspaceService workspaceService;

    public AuditLogService(AuditLogRepository auditLogRepository, WorkspaceService workspaceService) {
        this.auditLogRepository = auditLogRepository;
        this.workspaceService = workspaceService;
    }

    // Owner and Admin only. Returns the newest entries first, up to 200.
    @Transactional(readOnly = true)
    public List<AuditLogResponse> list(Long userId, Long workspaceId, int limit) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        workspaceService.requireRole(membership, Role.OWNER, Role.ADMIN);

        int size = Math.max(1, Math.min(limit, MAX_LIMIT));
        return auditLogRepository.findByWorkspaceIdOrderByIdDesc(workspaceId, PageRequest.of(0, size))
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
