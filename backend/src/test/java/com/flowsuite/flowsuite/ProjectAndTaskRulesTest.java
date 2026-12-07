package com.flowsuite.flowsuite;

import com.flowsuite.flowsuite.dto.AuditLogResponse;
import com.flowsuite.flowsuite.dto.CreateTaskRequest;
import com.flowsuite.flowsuite.dto.ProjectResponse;
import com.flowsuite.flowsuite.dto.TaskResponse;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.Task;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Role rules, assignee rules, archived-project rules and the audit trail.
class ProjectAndTaskRulesTest extends AbstractServiceTest {

    @Test
    void memberCannotCreateOrRenameProjects() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        User member = newUser("member");
        addMember(ws, member, Role.MEMBER);
        ProjectResponse project = projectService.create(owner.getId(), ws.getId(), "Plan");

        assertStatus(403, () -> projectService.create(member.getId(), ws.getId(), "Nope"));
        assertStatus(403, () -> projectService.rename(member.getId(), ws.getId(), project.id(), "Nope"));
    }

    @Test
    void memberCanWorkOnTasks() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        User member = newUser("member");
        addMember(ws, member, Role.MEMBER);
        ProjectResponse project = projectService.create(owner.getId(), ws.getId(), "Plan");

        TaskResponse task = taskService.create(member.getId(), ws.getId(), project.id(),
                new CreateTaskRequest("Write docs", null, null));
        TaskResponse done = taskService.changeStatus(member.getId(), ws.getId(), task.id(), Task.Status.DONE);

        assertEquals(Task.Status.DONE, done.status());
    }

    @Test
    void assigneeMustBeAMember() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        User outsider = newUser("outsider");
        ProjectResponse project = projectService.create(owner.getId(), ws.getId(), "Plan");

        assertStatus(400, () -> taskService.create(owner.getId(), ws.getId(), project.id(),
                new CreateTaskRequest("Task", outsider.getId(), null)));
    }

    @Test
    void archivedProjectRefusesNewTasksAndChanges() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        ProjectResponse project = projectService.create(owner.getId(), ws.getId(), "Plan");
        TaskResponse task = taskService.create(owner.getId(), ws.getId(), project.id(),
                new CreateTaskRequest("Task", null, null));
        projectService.archive(owner.getId(), ws.getId(), project.id());

        assertStatus(409, () -> taskService.create(owner.getId(), ws.getId(), project.id(),
                new CreateTaskRequest("Late task", null, null)));
        assertStatus(409, () -> taskService.changeStatus(owner.getId(), ws.getId(), task.id(), Task.Status.DONE));
    }

    @Test
    void auditLogRecordsProjectChangesNewestFirst() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        ProjectResponse project = projectService.create(owner.getId(), ws.getId(), "Plan");
        projectService.rename(owner.getId(), ws.getId(), project.id(), "Plan v2");
        projectService.archive(owner.getId(), ws.getId(), project.id());

        List<String> actions = auditLogService.list(owner.getId(), ws.getId(), 10).stream()
                .map(AuditLogResponse::action)
                .toList();
        assertEquals(List.of("PROJECT_ARCHIVED", "PROJECT_RENAMED", "PROJECT_CREATED"), actions);
    }

    @Test
    void memberCannotReadAuditLog() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Acme", owner);
        User member = newUser("member");
        addMember(ws, member, Role.MEMBER);

        assertStatus(403, () -> auditLogService.list(member.getId(), ws.getId(), 10));
    }
}
