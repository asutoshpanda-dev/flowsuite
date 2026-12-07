package com.flowsuite.flowsuite.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
public class Task {

    public enum Status { TODO, IN_PROGRESS, DONE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "assignee_user_id")
    private Long assigneeUserId;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Task() {
    }

    public Task(Long workspaceId, Long projectId, String title, Long assigneeUserId, LocalDate dueDate) {
        this.workspaceId = workspaceId;
        this.projectId = projectId;
        this.title = title;
        this.status = Status.TODO;
        this.assigneeUserId = assigneeUserId;
        this.dueDate = dueDate;
    }

    public void changeStatus(Status newStatus) {
        this.status = newStatus;
    }

    public void assignTo(Long userId) {
        this.assigneeUserId = userId;
    }

    public void changeDueDate(LocalDate newDueDate) {
        this.dueDate = newDueDate;
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public Status getStatus() { return status; }
    public Long getAssigneeUserId() { return assigneeUserId; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
