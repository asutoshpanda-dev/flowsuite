package com.flowsuite.flowsuite.repository;

import com.flowsuite.flowsuite.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Optional<Task> findByIdAndWorkspaceId(Long id, Long workspaceId);

    List<Task> findByProjectIdAndWorkspaceIdOrderByIdAsc(Long projectId, Long workspaceId);
}
