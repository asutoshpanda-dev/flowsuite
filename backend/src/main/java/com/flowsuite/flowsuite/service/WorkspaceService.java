package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.MemberResponse;
import com.flowsuite.flowsuite.dto.WorkspaceSummary;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.Arrays;
import java.util.List;

@Service
public class WorkspaceService {

    private final MembershipRepository membershipRepository;

    public WorkspaceService(MembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkspaceSummary> listMyWorkspaces(Long userId) {
        return membershipRepository.findByUserId(userId).stream()
                .map(m -> new WorkspaceSummary(
                        m.getWorkspace().getId(),
                        m.getWorkspace().getName(),
                        m.getRole().name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> listMembers(Long userId, Long workspaceId) {
        requireMembership(userId, workspaceId);
        return membershipRepository.findByWorkspaceId(workspaceId).stream()
                .map(this::toMemberResponse)
                .toList();
    }

    @Transactional
    public MemberResponse changeRole(Long userId, Long workspaceId, Long membershipId, Role newRole) {
        Membership actor = requireMembership(userId, workspaceId);
        requireRole(actor, Role.OWNER);

        Membership target = findMember(workspaceId, membershipId);
        if (target.getRole() == Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The Owner's role cannot be changed");
        }
        if (newRole == Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ownership cannot be transferred here");
        }

        target.changeRole(newRole);
        return toMemberResponse(target);
    }

    @Transactional
    public void removeMember(Long userId, Long workspaceId, Long membershipId) {
        Membership actor = requireMembership(userId, workspaceId);
        requireRole(actor, Role.OWNER, Role.ADMIN);

        Membership target = findMember(workspaceId, membershipId);
        if (target.getRole() == Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The Owner cannot be removed");
        }
        if (actor.getRole() == Role.ADMIN && target.getRole() != Role.MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admins can only remove members");
        }

        membershipRepository.delete(target);
    }

    // Non-members get 404, not 403, so they can't tell whether a workspace exists
    public Membership requireMembership(Long userId, Long workspaceId) {
        return membershipRepository.findByUserIdAndWorkspaceId(userId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found"));
    }

    public void requireRole(Membership actor, Role... allowed) {
        if (!Arrays.asList(allowed).contains(actor.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have permission to do this");
        }
    }

    private Membership findMember(Long workspaceId, Long membershipId) {
        return membershipRepository.findByIdAndWorkspaceId(membershipId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
    }

    private MemberResponse toMemberResponse(Membership m) {
        return new MemberResponse(
                m.getId(),
                m.getUser().getId(),
                m.getUser().getEmail(),
                m.getUser().getFullName(),
                m.getRole().name(),
                m.getCreatedAt());
    }
}