package com.flowsuite.flowsuite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateTaskRequest(
        @NotBlank(message = "Task title is required")
        @Size(max = 200, message = "Task title must be 200 characters or fewer")
        String title,
        Long assigneeUserId,
        LocalDate dueDate) {
}
