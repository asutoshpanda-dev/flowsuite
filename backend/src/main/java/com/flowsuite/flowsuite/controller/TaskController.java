package com.flowsuite.flowsuite.controller;

import com.flowsuite.flowsuite.dto.AssignTaskRequest;
import com.flowsuite.flowsuite.dto.ChangeDueDateRequest;
import com.flowsuite.flowsuite.dto.ChangeTaskStatusRequest;
import com.flowsuite.flowsuite.dto.CreateTaskRequest;
import com.flowsuite.flowsuite.dto.TaskResponse;
import com.flowsuite.flowsuite.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping("/projects/{projectId}/tasks")
    public List<TaskResponse> list(@AuthenticationPrincipal Long userId,
                                   @PathVariable Long workspaceId,
                                   @PathVariable Long projectId) {
        return taskService.list(userId, workspaceId, projectId);
    }

    @PostMapping("/projects/{projectId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@AuthenticationPrincipal Long userId,
                               @PathVariable Long workspaceId,
                               @PathVariable Long projectId,
                               @Valid @RequestBody CreateTaskRequest request) {
        return taskService.create(userId, workspaceId, projectId, request);
    }

    @PatchMapping("/tasks/{taskId}/status")
    public TaskResponse changeStatus(@AuthenticationPrincipal Long userId,
                                     @PathVariable Long workspaceId,
                                     @PathVariable Long taskId,
                                     @Valid @RequestBody ChangeTaskStatusRequest request) {
        return taskService.changeStatus(userId, workspaceId, taskId, request.status());
    }

    @PatchMapping("/tasks/{taskId}/assignee")
    public TaskResponse assign(@AuthenticationPrincipal Long userId,
                               @PathVariable Long workspaceId,
                               @PathVariable Long taskId,
                               @RequestBody AssignTaskRequest request) {
        return taskService.assign(userId, workspaceId, taskId, request.assigneeUserId());
    }

    @PatchMapping("/tasks/{taskId}/due-date")
    public TaskResponse changeDueDate(@AuthenticationPrincipal Long userId,
                                      @PathVariable Long workspaceId,
                                      @PathVariable Long taskId,
                                      @RequestBody ChangeDueDateRequest request) {
        return taskService.changeDueDate(userId, workspaceId, taskId, request.dueDate());
    }
}
