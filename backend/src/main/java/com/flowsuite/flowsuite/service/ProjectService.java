package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.ProjectResponse;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Project;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.repository.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final WorkspaceService workspaceService;
    private final SubscriptionService subscriptionService;
    private final AuditService auditService;

    public ProjectService(ProjectRepository projectRepository,
                          WorkspaceService workspaceService,
                          SubscriptionService subscriptionService,
                          AuditService auditService) {
        this.projectRepository = projectRepository;
        this.workspaceService = workspaceService;
        this.subscriptionService = subscriptionService;
        this.auditService = auditService;
    }

    // Any member can see the projects.
    @Transactional(readOnly = true)
    public List<ProjectResponse> list(Long userId, Long workspaceId) {
        workspaceService.requireMembership(userId, workspaceId);
        return projectRepository.findByWorkspaceIdOrderByIdAsc(workspaceId)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    // Owner and Admin manage projects. The plan limit is checked before saving.
    @Transactional
    public ProjectResponse create(Long userId, Long workspaceId, String name) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        workspaceService.requireRole(membership, Role.OWNER, Role.ADMIN);

        subscriptionService.ensureRoomForProject(workspaceId);

        Project project = projectRepository.save(new Project(workspaceId, name.trim()));
        auditService.record(workspaceId, userId, "PROJECT_CREATED", "PROJECT", project.getId());
        return ProjectResponse.from(project);
    }

    @Transactional
    public ProjectResponse rename(Long userId, Long workspaceId, Long projectId, String name) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        workspaceService.requireRole(membership, Role.OWNER, Role.ADMIN);

        Project project = findProject(workspaceId, projectId);
        ensureNotArchived(project);

        // No save() call needed: the entity is managed, so the change is written at commit.
        project.rename(name.trim());
        auditService.record(workspaceId, userId, "PROJECT_RENAMED", "PROJECT", projectId);
        return ProjectResponse.from(project);
    }

    // Archiving frees a slot under the plan limit. The row stays, so its history is kept.
    @Transactional
    public ProjectResponse archive(Long userId, Long workspaceId, Long projectId) {
        Membership membership = workspaceService.requireMembership(userId, workspaceId);
        workspaceService.requireRole(membership, Role.OWNER, Role.ADMIN);

        Project project = findProject(workspaceId, projectId);
        ensureNotArchived(project);

        project.archive();
        auditService.record(workspaceId, userId, "PROJECT_ARCHIVED", "PROJECT", projectId);
        return ProjectResponse.from(project);
    }

    private Project findProject(Long workspaceId, Long projectId) {
        // Looking up by both IDs means a project from another workspace returns 404.
        return projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private void ensureNotArchived(Project project) {
        if (project.isArchived()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project is archived");
        }
    }
}
