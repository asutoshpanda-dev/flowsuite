package com.flowsuite.flowsuite;

import com.flowsuite.flowsuite.dto.CreateTaskRequest;
import com.flowsuite.flowsuite.dto.ProjectResponse;
import com.flowsuite.flowsuite.dto.TaskResponse;
import com.flowsuite.flowsuite.model.Task;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// A user from one workspace must never see or change another workspace's data.
class WorkspaceIsolationTest extends AbstractServiceTest {

    @Test
    void outsiderCannotListAnotherWorkspacesProjects() {
        User alice = newUser("alice");
        User bob = newUser("bob");
        Workspace aliceWs = newWorkspace("Alice Co", alice);
        newWorkspace("Bob Co", bob);
        projectService.create(alice.getId(), aliceWs.getId(), "Secret");

        assertStatus(404, () -> projectService.list(bob.getId(), aliceWs.getId()));
    }

    @Test
    void outsiderCannotCreateProjectInAnotherWorkspace() {
        User alice = newUser("alice");
        User bob = newUser("bob");
        Workspace aliceWs = newWorkspace("Alice Co", alice);
        newWorkspace("Bob Co", bob);

        assertStatus(404, () -> projectService.create(bob.getId(), aliceWs.getId(), "Hijack"));
    }

    @Test
    void outsiderCannotReadOrChangeAnotherWorkspacesTasks() {
        User alice = newUser("alice");
        User bob = newUser("bob");
        Workspace aliceWs = newWorkspace("Alice Co", alice);
        Workspace bobWs = newWorkspace("Bob Co", bob);
        ProjectResponse project = projectService.create(alice.getId(), aliceWs.getId(), "Secret");
        TaskResponse task = taskService.create(alice.getId(), aliceWs.getId(), project.id(),
                new CreateTaskRequest("Private task", null, null));

        // Bob tries to read the tasks through Alice's workspace.
        assertStatus(404, () -> taskService.list(bob.getId(), aliceWs.getId(), project.id()));
        // Bob tries to change Alice's task through his own workspace.
        assertStatus(404, () -> taskService.changeStatus(bob.getId(), bobWs.getId(), task.id(), Task.Status.DONE));
    }

    @Test
    void outsiderCannotReadAnotherWorkspacesAuditLog() {
        User alice = newUser("alice");
        User bob = newUser("bob");
        Workspace aliceWs = newWorkspace("Alice Co", alice);
        newWorkspace("Bob Co", bob);
        projectService.create(alice.getId(), aliceWs.getId(), "Secret");

        assertStatus(404, () -> auditLogService.list(bob.getId(), aliceWs.getId(), 10));
    }

    @Test
    void ownerStillSeesOwnData() {
        User alice = newUser("alice");
        Workspace aliceWs = newWorkspace("Alice Co", alice);
        projectService.create(alice.getId(), aliceWs.getId(), "Mine");

        assertEquals(1, projectService.list(alice.getId(), aliceWs.getId()).size());
    }
}
