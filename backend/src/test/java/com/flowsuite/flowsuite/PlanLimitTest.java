package com.flowsuite.flowsuite;

import com.flowsuite.flowsuite.dto.ProjectResponse;
import com.flowsuite.flowsuite.dto.SubscriptionResponse;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Plan limits: refused when over the limit, freed by archiving, and enforced on downgrade.
class PlanLimitTest extends AbstractServiceTest {

    @Test
    void freePlanAllowsTwoActiveProjectsAndRefusesThird() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Free Co", owner);
        projectService.create(owner.getId(), ws.getId(), "One");
        projectService.create(owner.getId(), ws.getId(), "Two");

        assertStatus(402, () -> projectService.create(owner.getId(), ws.getId(), "Three"));
    }

    @Test
    void archivingAProjectFreesASlot() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Free Co", owner);
        ProjectResponse one = projectService.create(owner.getId(), ws.getId(), "One");
        projectService.create(owner.getId(), ws.getId(), "Two");
        projectService.archive(owner.getId(), ws.getId(), one.id());

        ProjectResponse three = projectService.create(owner.getId(), ws.getId(), "Three");
        assertEquals("Three", three.name());
    }

    @Test
    void freePlanRefusesMembersBeyondItsLimit() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Free Co", owner);
        addMember(ws, newUser("second"), Role.MEMBER); // 2 members now, FREE allows 3

        subscriptionService.ensureRoomForMember(ws.getId(), 0); // room for one more: no error
        assertStatus(402, () -> subscriptionService.ensureRoomForMember(ws.getId(), 1)); // one invite pending
    }

    @Test
    void downgradeIsRefusedWhileTooManyActiveProjects() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Pro Co", owner);
        subscriptionService.changePlan(owner.getId(), ws.getId(), "PRO");
        ProjectResponse one = projectService.create(owner.getId(), ws.getId(), "One");
        ProjectResponse two = projectService.create(owner.getId(), ws.getId(), "Two");
        projectService.create(owner.getId(), ws.getId(), "Three");

        assertStatus(409, () -> subscriptionService.cancel(owner.getId(), ws.getId()));

        // Archive two projects, leaving one active. Now the downgrade is allowed.
        projectService.archive(owner.getId(), ws.getId(), one.id());
        projectService.archive(owner.getId(), ws.getId(), two.id());
        SubscriptionResponse after = subscriptionService.cancel(owner.getId(), ws.getId());
        assertEquals("FREE", after.planName());
    }

    @Test
    void downgradeIsRefusedWhileTooManyMembers() {
        User owner = newUser("owner");
        Workspace ws = newWorkspace("Pro Co", owner);
        subscriptionService.changePlan(owner.getId(), ws.getId(), "PRO");
        for (int i = 1; i <= 3; i++) {
            addMember(ws, newUser("member" + i), Role.MEMBER); // 4 members in total, FREE allows 3
        }

        assertStatus(409, () -> subscriptionService.cancel(owner.getId(), ws.getId()));
    }
}
