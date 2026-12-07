package com.flowsuite.flowsuite.dto;

public record SignupResponse(Long userId, Long workspaceId, String email, String role) {
}