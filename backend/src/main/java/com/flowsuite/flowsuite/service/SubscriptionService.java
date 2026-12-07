package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.SubscriptionResponse;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Plan;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.Subscription;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import com.flowsuite.flowsuite.repository.PlanRepository;
import com.flowsuite.flowsuite.repository.SubscriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;

@Service
public class SubscriptionService {

    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final MembershipRepository membershipRepository;
    private final WorkspaceService workspaceService;

    public SubscriptionService(PlanRepository planRepository,
                               SubscriptionRepository subscriptionRepository,
                               MembershipRepository membershipRepository,
                               WorkspaceService workspaceService) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.membershipRepository = membershipRepository;
        this.workspaceService = workspaceService;
    }

    @Transactional
    public void createFreeSubscription(Long workspaceId) {
        Plan free = planRepository.findByName("FREE")
                .orElseThrow(() -> new IllegalStateException("The FREE plan is missing from the plans table"));
        subscriptionRepository.save(new Subscription(workspaceId, free.getId()));
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse getSubscription(Long userId, Long workspaceId) {
        workspaceService.requireMembership(userId, workspaceId);
        return toResponse(workspaceId, findSubscription(workspaceId));
    }

    // Simulated checkout: no payment is taken, the plan just changes. Owner only.
    @Transactional
    public SubscriptionResponse changePlan(Long userId, Long workspaceId, String planName) {
        requireOwner(userId, workspaceId);

        Plan newPlan = planRepository.findByName(planName.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown plan: " + planName));

        Subscription subscription = findSubscription(workspaceId);
        ensureUsageFits(workspaceId, newPlan);
        subscription.changePlan(newPlan.getId());

        return toResponse(workspaceId, subscription);
    }

    // Cancelling moves the workspace back to the FREE plan. Owner only.
    @Transactional
    public SubscriptionResponse cancel(Long userId, Long workspaceId) {
        requireOwner(userId, workspaceId);

        Plan free = planRepository.findByName("FREE")
                .orElseThrow(() -> new IllegalStateException("The FREE plan is missing from the plans table"));

        Subscription subscription = findSubscription(workspaceId);
        ensureUsageFits(workspaceId, free);
        subscription.changePlan(free.getId());

        return toResponse(workspaceId, subscription);
    }

    // Throws if adding one more member would go past the plan's limit.
    // pendingInvitations: invitations that were sent but not yet accepted.
    @Transactional(readOnly = true)
    public void ensureRoomForMember(Long workspaceId, long pendingInvitations) {
        Plan plan = planOf(findSubscription(workspaceId));
        long members = membershipRepository.countByWorkspaceId(workspaceId);

        if (members + pendingInvitations >= plan.getMaxMembers()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Member limit reached for the " + plan.getName()
                            + " plan (" + plan.getMaxMembers() + " members)");
        }
    }

    // Downgrade check: the workspace's current usage must fit the new plan's limits
    private void ensureUsageFits(Long workspaceId, Plan plan) {
        long members = membershipRepository.countByWorkspaceId(workspaceId);
        long projects = currentProjectCount(workspaceId);

        if (members > plan.getMaxMembers()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot switch to " + plan.getName() + ": this workspace has " + members
                            + " members, but the plan allows " + plan.getMaxMembers());
        }
        if (projects > plan.getMaxProjects()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot switch to " + plan.getName() + ": this workspace has " + projects
                            + " projects, but the plan allows " + plan.getMaxProjects());
        }
    }

    // Projects are added in Phase 4. Until then, no workspace has any.
    private long currentProjectCount(Long workspaceId) {
        return 0;
    }

    private void requireOwner(Long userId, Long workspaceId) {
        Membership actor = workspaceService.requireMembership(userId, workspaceId);
        workspaceService.requireRole(actor, Role.OWNER);
    }

    private Subscription findSubscription(Long workspaceId) {
        return subscriptionRepository.findByWorkspaceId(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }

    private Plan planOf(Subscription subscription) {
        return planRepository.findById(subscription.getPlanId())
                .orElseThrow(() -> new IllegalStateException("Plan not found for subscription"));
    }

    private SubscriptionResponse toResponse(Long workspaceId, Subscription subscription) {
        Plan plan = planOf(subscription);
        return new SubscriptionResponse(
                plan.getName(),
                subscription.getStatus().name(),
                membershipRepository.countByWorkspaceId(workspaceId),
                plan.getMaxMembers(),
                plan.getMaxProjects()
        );
    }
}