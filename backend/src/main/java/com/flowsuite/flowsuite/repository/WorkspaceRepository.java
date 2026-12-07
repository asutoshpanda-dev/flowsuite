package com.flowsuite.flowsuite.repository;

import com.flowsuite.flowsuite.model.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {
}