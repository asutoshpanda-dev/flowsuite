package com.flowsuite.flowsuite.dto;

import com.flowsuite.flowsuite.model.Project;
import java.time.LocalDateTime;

public record ProjectResponse(Long id, String name, boolean archived, LocalDateTime createdAt) {

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.isArchived(),
                project.getCreatedAt());
    }
}
