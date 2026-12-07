package com.flowsuite.flowsuite.model;

import jakarta.persistence.*;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    public enum Status { ACTIVE, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false, unique = true)
    private Long workspaceId;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    protected Subscription() {
    }

    public Subscription(Long workspaceId, Long planId) {
        this.workspaceId = workspaceId;
        this.planId = planId;
        this.status = Status.ACTIVE;
    }

    // Switches the workspace to another plan
    public void changePlan(Long newPlanId) {
        this.planId = newPlanId;
        this.status = Status.ACTIVE;
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getPlanId() { return planId; }
    public Status getStatus() { return status; }
}