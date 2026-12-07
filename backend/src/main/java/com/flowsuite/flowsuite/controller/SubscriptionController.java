package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.ChangePlanRequest;
import com.flowsuite.flowsuite.dto.SubscriptionResponse;
import com.flowsuite.flowsuite.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/subscription")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping
    public SubscriptionResponse get(@AuthenticationPrincipal Long userId,
                                    @PathVariable Long workspaceId) {
        return subscriptionService.getSubscription(userId, workspaceId);
    }

    @PutMapping("/plan")
    public SubscriptionResponse changePlan(@AuthenticationPrincipal Long userId,
                                           @PathVariable Long workspaceId,
                                           @Valid @RequestBody ChangePlanRequest request) {
        return subscriptionService.changePlan(userId, workspaceId, request.plan());
    }

    @PostMapping("/cancel")
    public SubscriptionResponse cancel(@AuthenticationPrincipal Long userId,
                                       @PathVariable Long workspaceId) {
        return subscriptionService.cancel(userId, workspaceId);
    }
}