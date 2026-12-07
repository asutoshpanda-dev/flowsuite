package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.CreateTaskRequest;
import com.flowsuite.flowsuite.dto.TaskResponse;
import com.flowsuite.flowsuite.model.Project;
import com.flowsuite.flowsuite.model.Task;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import com.flowsuite.flowsuite.repository.ProjectRepository;
import com.flowsuite.flowsuite.repository.TaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;
    private final WorkspaceService workspaceService;
    private final AuditService auditService;

    public TaskService(TaskRepository taskRepository,
                       ProjectRepository projectRepository,
                       MembershipRepository membershipRepository,
                       WorkspaceService workspaceService,
                       AuditService auditService) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.workspaceService = workspaceService;
        this.auditService = auditService;
    }

    // Any member can see the tasks in a project.
    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long userId, Long workspaceId, Long projectId) {
        workspaceService.requireMembership(userId, workspaceId);
        findProject(workspaceId, projectId);
        return taskRepository.findByProjectIdAndWorkspaceIdOrderByIdAsc(projectId, workspaceId)
                .stream()
                .map(TaskResponse::from)
                .toList();
    }

    // Any member can work on tasks. Tasks can't be added to an archived project.
    @Transactional
    public TaskResponse create(Long userId, Long workspaceId, Long projectId, CreateTaskRequest request) {
        workspaceService.requireMembership(userId, workspaceId);
        ensureNotArchived(findProject(workspaceId, projectId));

        if (request.assigneeUserId() != null) {
            ensureMember(workspaceId, request.assigneeUserId());
        }

        Task task = taskRepository.save(new Task(
                workspaceId,
                projectId,
                request.title().trim(),
                request.assigneeUserId(),
                request.dueDate()));
        auditService.record(workspaceId, userId, "TASK_CREATED", "TASK", task.getId());
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse changeStatus(Long userId, Long workspaceId, Long taskId, Task.Status status) {
        workspaceService.requireMembership(userId, workspaceId);
        Task task = findEditableTask(workspaceId, taskId);

        task.changeStatus(status);
        auditService.record(workspaceId, userId, "TASK_STATUS_CHANGED", "TASK", taskId);
        return TaskResponse.from(task);
    }

    // Passing null unassigns the task.
    @Transactional
    public TaskResponse assign(Long userId, Long workspaceId, Long taskId, Long assigneeUserId) {
        workspaceService.requireMembership(userId, workspaceId);
        Task task = findEditableTask(workspaceId, taskId);

        if (assigneeUserId != null) {
            ensureMember(workspaceId, assigneeUserId);
        }
        task.assignTo(assigneeUserId);
        auditService.record(workspaceId, userId, "TASK_ASSIGNED", "TASK", taskId);
        return TaskResponse.from(task);
    }

    // Passing null clears the due date.
    @Transactional
    public TaskResponse changeDueDate(Long userId, Long workspaceId, Long taskId, LocalDate dueDate) {
        workspaceService.requireMembership(userId, workspaceId);
        Task task = findEditableTask(workspaceId, taskId);

        task.changeDueDate(dueDate);
        auditService.record(workspaceId, userId, "TASK_DUE_DATE_CHANGED", "TASK", taskId);
        return TaskResponse.from(task);
    }

    private Project findProject(Long workspaceId, Long projectId) {
        // Looking up by both IDs means a project from another workspace returns 404.
        return projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Task findTask(Long workspaceId, Long taskId) {
        return taskRepository.findByIdAndWorkspaceId(taskId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
    }

    // Changing a task is refused while its project is archived.
    private Task findEditableTask(Long workspaceId, Long taskId) {
        Task task = findTask(workspaceId, taskId);
        ensureNotArchived(findProject(workspaceId, task.getProjectId()));
        return task;
    }

    private void ensureNotArchived(Project project) {
        if (project.isArchived()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project is archived");
        }
    }

    private void ensureMember(Long workspaceId, Long userId) {
        membershipRepository.findByUserIdAndWorkspaceId(userId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Assignee is not a member of this workspace"));
    }
}
