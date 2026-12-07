package com.flowsuite.flowsuite.dto;

import jakarta.validation.constraints.NotBlank;

public record ChangePlanRequest(@NotBlank String plan) {
}