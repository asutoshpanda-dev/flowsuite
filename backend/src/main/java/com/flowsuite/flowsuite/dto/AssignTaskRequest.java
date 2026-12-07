package com.flowsuite.flowsuite.dto;

// Send null to unassign the task.
public record AssignTaskRequest(Long assigneeUserId) {
}
