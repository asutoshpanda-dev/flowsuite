package com.flowsuite.flowsuite.repository;

import com.flowsuite.flowsuite.model.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    List<Membership> findByWorkspaceId(Long workspaceId);

    List<Membership> findByUserId(Long userId);

    Optional<Membership> findByUserIdAndWorkspaceId(Long userId, Long workspaceId);

    Optional<Membership> findByIdAndWorkspaceId(Long id, Long workspaceId);

    long countByWorkspaceId(Long workspaceId);
}