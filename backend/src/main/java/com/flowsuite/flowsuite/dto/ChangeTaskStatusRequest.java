package com.flowsuite.flowsuite.dto;

import com.flowsuite.flowsuite.model.Task;
import jakarta.validation.constraints.NotNull;

public record ChangeTaskStatusRequest(
        @NotNull(message = "Status is required") Task.Status status) {
}
