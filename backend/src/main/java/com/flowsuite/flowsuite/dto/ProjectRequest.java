package com.flowsuite.flowsuite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRequest(
        @NotBlank(message = "Project name is required")
        @Size(max = 100, message = "Project name must be 100 characters or fewer")
        String name) {
}
