package com.flowsuite.flowsuite.dto;

import com.flowsuite.flowsuite.model.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull Role role) {
}