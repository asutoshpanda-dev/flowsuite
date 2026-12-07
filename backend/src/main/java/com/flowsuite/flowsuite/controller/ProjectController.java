package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.ProjectRequest;
import com.flowsuite.flowsuite.dto.ProjectResponse;
import com.flowsuite.flowsuite.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponse> list(@AuthenticationPrincipal Long userId,
                                      @PathVariable Long workspaceId) {
        return projectService.list(userId, workspaceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@AuthenticationPrincipal Long userId,
                                  @PathVariable Long workspaceId,
                                  @Valid @RequestBody ProjectRequest request) {
        return projectService.create(userId, workspaceId, request.name());
    }

    @PutMapping("/{projectId}")
    public ProjectResponse rename(@AuthenticationPrincipal Long userId,
                                  @PathVariable Long workspaceId,
                                  @PathVariable Long projectId,
                                  @Valid @RequestBody ProjectRequest request) {
        return projectService.rename(userId, workspaceId, projectId, request.name());
    }

    @PostMapping("/{projectId}/archive")
    public ProjectResponse archive(@AuthenticationPrincipal Long userId,
                                   @PathVariable Long workspaceId,
                                   @PathVariable Long projectId) {
        return projectService.archive(userId, workspaceId, projectId);
    }
}
