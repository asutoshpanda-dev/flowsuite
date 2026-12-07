package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.AcceptInvitationRequest;
import com.flowsuite.flowsuite.dto.AcceptInvitationResponse;
import com.flowsuite.flowsuite.dto.CreateInvitationRequest;
import com.flowsuite.flowsuite.dto.InvitationCreatedResponse;
import com.flowsuite.flowsuite.service.InvitationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(InvitationService invitationService) {
        this.invitationService = invitationService;
    }

    @PostMapping("/api/workspaces/{workspaceId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationCreatedResponse create(@AuthenticationPrincipal Long userId,
                                            @PathVariable Long workspaceId,
                                            @Valid @RequestBody CreateInvitationRequest request) {
        return invitationService.createInvitation(userId, workspaceId, request);
    }

    @PostMapping("/api/invitations/accept")
    public AcceptInvitationResponse accept(@AuthenticationPrincipal Long userId,
                                           @Valid @RequestBody AcceptInvitationRequest request) {
        return invitationService.acceptInvitation(userId, request.token());
    }
}