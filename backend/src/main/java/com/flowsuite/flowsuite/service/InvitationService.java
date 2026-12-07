package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.AcceptInvitationResponse;
import com.flowsuite.flowsuite.dto.CreateInvitationRequest;
import com.flowsuite.flowsuite.dto.InvitationCreatedResponse;
import com.flowsuite.flowsuite.model.Invitation;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import com.flowsuite.flowsuite.repository.InvitationRepository;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import com.flowsuite.flowsuite.repository.UserRepository;
import com.flowsuite.flowsuite.security.TokenUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class InvitationService {

    private static final int INVITE_DAYS = 7;

    private final InvitationRepository invitationRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final WorkspaceService workspaceService;
    private final SubscriptionService subscriptionService;
    private final String frontendUrl;

    public InvitationService(InvitationRepository invitationRepository,
                             MembershipRepository membershipRepository,
                             UserRepository userRepository,
                             WorkspaceService workspaceService,
                             SubscriptionService subscriptionService,
                             @Value("${app.frontend-url}") String frontendUrl) {
        this.invitationRepository = invitationRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.workspaceService = workspaceService;
        this.subscriptionService = subscriptionService;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public InvitationCreatedResponse createInvitation(Long actorUserId, Long workspaceId,
                                                      CreateInvitationRequest request) {
        Membership actor = workspaceService.requireMembership(actorUserId, workspaceId);
        workspaceService.requireRole(actor, Role.OWNER, Role.ADMIN);

        Role role = request.role();
        if (role == Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ownership cannot be given by invitation");
        }
        if (actor.getRole() == Role.ADMIN && role == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the Owner can invite Admins");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (isAlreadyMember(email, workspaceId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This person is already a member");
        }

        // Plan limit: members plus waiting invitations must stay below the plan's member limit
        long pending = invitationRepository.countByWorkspaceIdAndAcceptedAtIsNullAndExpiresAtAfter(
                workspaceId, LocalDateTime.now());
        subscriptionService.ensureRoomForMember(workspaceId, pending);

        // The raw token goes into the link once. Only its hash is saved.
        String rawToken = TokenUtils.generateToken();
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(INVITE_DAYS);
        Invitation invitation = invitationRepository.save(new Invitation(
                actor.getWorkspace(), actor.getUser(), email, role,
                TokenUtils.sha256(rawToken), expiresAt));

        return new InvitationCreatedResponse(
                invitation.getId(),
                email,
                role.name(),
                expiresAt,
                frontendUrl + "/invite/" + rawToken);
    }

    @Transactional
    public AcceptInvitationResponse acceptInvitation(Long userId, String rawToken) {
        Invitation invitation = invitationRepository.findByTokenHash(TokenUtils.sha256(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Workspace workspace = invitation.getWorkspace();

        if (invitation.getAcceptedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This invitation has already been used");
        }
        if (invitation.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This invitation has expired");
        }
        if (!user.getEmail().equalsIgnoreCase(invitation.getEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This invitation was sent to a different email address");
        }
        if (membershipRepository.findByUserIdAndWorkspaceId(userId, workspace.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already a member of this workspace");
        }

        // Plan limit: check again at acceptance, because the member count may have changed since the invite
        subscriptionService.ensureRoomForMember(workspace.getId(), 0);

        membershipRepository.save(new Membership(user, workspace, invitation.getRole()));
        invitation.markAccepted();

        return new AcceptInvitationResponse(workspace.getId(), workspace.getName(), invitation.getRole().name());
    }

    private boolean isAlreadyMember(String email, Long workspaceId) {
        return userRepository.findByEmail(email)
                .map(user -> membershipRepository.findByUserIdAndWorkspaceId(user.getId(), workspaceId).isPresent())
                .orElse(false);
    }
}