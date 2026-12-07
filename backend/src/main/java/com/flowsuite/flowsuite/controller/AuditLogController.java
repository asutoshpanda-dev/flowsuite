package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.AuditLogResponse;
import com.flowsuite.flowsuite.service.AuditLogService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<AuditLogResponse> list(@AuthenticationPrincipal Long userId,
                                       @PathVariable Long workspaceId,
                                       @RequestParam(defaultValue = "50") int limit) {
        return auditLogService.list(userId, workspaceId, limit);
    }
}
