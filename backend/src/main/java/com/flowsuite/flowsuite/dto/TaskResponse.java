package com.flowsuite.flowsuite.dto;

import com.flowsuite.flowsuite.model.Task;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TaskResponse(
        Long id,
        Long projectId,
        String title,
        Task.Status status,
        Long assigneeUserId,
        LocalDate dueDate,
        LocalDateTime createdAt) {

    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getProjectId(),
                task.getTitle(),
                task.getStatus(),
                task.getAssigneeUserId(),
                task.getDueDate(),
                task.getCreatedAt());
    }
}
