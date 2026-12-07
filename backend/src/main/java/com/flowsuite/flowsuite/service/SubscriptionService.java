package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.SubscriptionResponse;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Plan;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.Subscription;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import com.flowsuite.flowsuite.repository.PlanRepository;
import com.flowsuite.flowsuite.repository.ProjectRepository;
import com.flowsuite.flowsuite.repository.SubscriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SubscriptionService {

    private static final String FREE_PLAN = "FREE";

    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final MembershipRepository membershipRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceService workspaceService;

    public SubscriptionService(PlanRepository planRepository,
                               SubscriptionRepository subscriptionRepository,
                               MembershipRepository membershipRepository,
                               ProjectRepository projectRepository,
                               WorkspaceService workspaceService) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.membershipRepository = membershipRepository;
        this.projectRepository = projectRepository;
        this.workspaceService = workspaceService;
    }

    @Transactional
    public void createFreeSubscription(Long workspaceId) {
        Plan free = findPlanByName(FREE_PLAN);
        subscriptionRepository.save(new Subscription(workspaceId, free.getId()));
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse getSubscription(Long userId, Long workspaceId) {
        workspaceService.requireMembership(userId, workspaceId);
        return toResponse(workspaceId);
    }

    @Transactional
    public SubscriptionResponse changePlan(Long userId, Long workspaceId, String planName) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        requireOwner(membership);

        Plan target = planRepository.findByName(planName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown plan: " + planName));
        Subscription subscription = findSubscription(workspaceId);

        ensureUsageFits(workspaceId, target);
        subscription.changePlan(target.getId());
        return toResponse(workspaceId);
    }

    // Cancel moves the workspace back to FREE. It is refused if usage is over FREE's limits.
    @Transactional
    public SubscriptionResponse cancel(Long userId, Long workspaceId) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        requireOwner(membership);

        Plan free = findPlanByName(FREE_PLAN);
        Subscription subscription = findSubscription(workspaceId);

        ensureUsageFits(workspaceId, free);
        subscription.changePlan(free.getId());
        return toResponse(workspaceId);
    }

    // Called by InvitationService. Pending invitations count toward the limit when inviting.
    @Transactional(readOnly = true)
    public void ensureRoomForMember(Long workspaceId, long pendingInvitations) {
        Plan plan = planOf(findSubscription(workspaceId));
        long used = membershipRepository.countByWorkspaceId(workspaceId) + pendingInvitations;
        if (used >= plan.getMaxMembers()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Member limit reached for the " + plan.getName() + " plan (" + plan.getMaxMembers() + " members)");
        }
    }

    // Called by ProjectService before a project is created. Archived projects do not count.
    @Transactional(readOnly = true)
    public void ensureRoomForProject(Long workspaceId) {
        Plan plan = planOf(findSubscription(workspaceId));
        long active = projectRepository.countByWorkspaceIdAndArchivedFalse(workspaceId);
        if (active >= plan.getMaxProjects()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Project limit reached for the " + plan.getName() + " plan (" + plan.getMaxProjects() + " projects)");
        }
    }

    // Used when downgrading: current usage must fit the target plan's limits.
    private void ensureUsageFits(Long workspaceId, Plan target) {
        long members = membershipRepository.countByWorkspaceId(workspaceId);
        if (members > target.getMaxMembers()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot switch to " + target.getName() + ": " + members + " members, limit is "
                            + target.getMaxMembers() + ". Remove members first.");
        }

        long projects = projectRepository.countByWorkspaceIdAndArchivedFalse(workspaceId);
        if (projects > target.getMaxProjects()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot switch to " + target.getName() + ": " + projects + " active projects, limit is "
                            + target.getMaxProjects() + ". Archive projects first.");
        }
    }

    private void requireOwner(Membership membership) {
        workspaceService.requireRole(membership, Role.OWNER);
    }

    private Plan findPlanByName(String name) {
        return planRepository.findByName(name)
                .orElseThrow(() -> new IllegalStateException(name + " plan is missing from the plans table"));
    }

    private Subscription findSubscription(Long workspaceId) {
        return subscriptionRepository.findByWorkspaceId(workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription not found"));
    }

    private Plan planOf(Subscription subscription) {
        return planRepository.findById(subscription.getPlanId())
                .orElseThrow(() -> new IllegalStateException("Plan " + subscription.getPlanId() + " is missing"));
    }

    private SubscriptionResponse toResponse(Long workspaceId) {
        Subscription subscription = findSubscription(workspaceId);
        Plan plan = planOf(subscription);
        return new SubscriptionResponse(
                plan.getName(),
                subscription.getStatus().name(),
                membershipRepository.countByWorkspaceId(workspaceId),
                plan.getMaxMembers(),
                plan.getMaxProjects());
    }
}
