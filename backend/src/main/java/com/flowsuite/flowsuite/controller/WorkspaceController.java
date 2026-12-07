package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.ChangeRoleRequest;
import com.flowsuite.flowsuite.dto.MemberResponse;
import com.flowsuite.flowsuite.dto.WorkspaceSummary;
import com.flowsuite.flowsuite.service.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping
    public List<WorkspaceSummary> myWorkspaces(@AuthenticationPrincipal Long userId) {
        return workspaceService.listMyWorkspaces(userId);
    }

    @GetMapping("/{workspaceId}/members")
    public List<MemberResponse> members(@AuthenticationPrincipal Long userId,
                                        @PathVariable Long workspaceId) {
        return workspaceService.listMembers(userId, workspaceId);
    }

    @PatchMapping("/{workspaceId}/members/{membershipId}/role")
    public MemberResponse changeRole(@AuthenticationPrincipal Long userId,
                                     @PathVariable Long workspaceId,
                                     @PathVariable Long membershipId,
                                     @Valid @RequestBody ChangeRoleRequest request) {
        return workspaceService.changeRole(userId, workspaceId, membershipId, request.role());
    }

    @DeleteMapping("/{workspaceId}/members/{membershipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@AuthenticationPrincipal Long userId,
                             @PathVariable Long workspaceId,
                             @PathVariable Long membershipId) {
        workspaceService.removeMember(userId, workspaceId, membershipId);
    }
}