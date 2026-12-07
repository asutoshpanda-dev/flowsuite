package com.flowsuite.flowsuite.repository;

import com.flowsuite.flowsuite.model.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    // Invitations that are still waiting: not accepted yet and not expired
    long countByWorkspaceIdAndAcceptedAtIsNullAndExpiresAtAfter(Long workspaceId, LocalDateTime now);
}