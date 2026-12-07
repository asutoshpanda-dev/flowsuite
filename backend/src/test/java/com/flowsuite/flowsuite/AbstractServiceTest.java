package com.flowsuite.flowsuite;

import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import com.flowsuite.flowsuite.service.AuditLogService;
import com.flowsuite.flowsuite.service.ProjectService;
import com.flowsuite.flowsuite.service.SubscriptionService;
import com.flowsuite.flowsuite.service.TaskService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Runs against an in-memory H2 database instead of MySQL. Flyway is off, and Hibernate
// builds the tables from the entities. Every test rolls back when it finishes.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:flowsuite;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.jwt.secret=testsecretkeytestsecretkeytestsecretkeytestsecretkey0123456789",
        "app.jwt.access-token-minutes=15",
        "app.jwt.refresh-token-days=14",
        "app.frontend-url=http://localhost:3000"
})
@Transactional
public abstract class AbstractServiceTest {

    @Autowired protected EntityManager em;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected SubscriptionService subscriptionService;
    @Autowired protected ProjectService projectService;
    @Autowired protected TaskService taskService;
    @Autowired protected AuditLogService auditLogService;

    // Each test starts with the three plans. The test transaction rolls them back afterwards.
    @BeforeEach
    void seedPlans() {
        jdbc.update("INSERT INTO plans (name, max_members, max_projects) VALUES ('FREE', 3, 2)");
        jdbc.update("INSERT INTO plans (name, max_members, max_projects) VALUES ('PRO', 10, 10)");
        jdbc.update("INSERT INTO plans (name, max_members, max_projects) VALUES ('BUSINESS', 50, 100)");
    }

    protected User newUser(String name) {
        User user = new User(name + "@test.local", "not-a-real-hash", name);
        em.persist(user);
        return user;
    }

    // Creates a workspace owned by the given user, on the FREE plan.
    protected Workspace newWorkspace(String name, User owner) {
        Workspace workspace = new Workspace(name);
        em.persist(workspace);
        em.persist(new Membership(owner, workspace, Role.OWNER));
        subscriptionService.createFreeSubscription(workspace.getId());
        return workspace;
    }

    protected void addMember(Workspace workspace, User user, Role role) {
        em.persist(new Membership(user, workspace, role));
    }

    // Checks that the action throws an HTTP error with the expected status code.
    protected static void assertStatus(int expected, Executable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action);
        assertEquals(expected, ex.getStatusCode().value());
    }
}
